package net.kohsi.app;

import android.media.*;
import java.io.*;
import java.nio.*;
import java.util.Arrays;

/** Decode one audio track, keeping only a minute of mono samples in memory. */
final class AudioJob {
    interface Sink { void accept(short[] pcm, int seconds) throws Exception; }
    static void run(File file, Sink sink) throws Exception {
        MediaExtractor extractor = new MediaExtractor();
        MediaCodec codec = null;
        try {
            extractor.setDataSource(file.getPath());
            MediaFormat format = null;
            for (int i=0; i<extractor.getTrackCount(); i++) {
                MediaFormat track = extractor.getTrackFormat(i);
                if(track.getString(MediaFormat.KEY_MIME).startsWith("audio/")){
                    extractor.selectTrack(i);
                    format = track;
                    break;
                }
            }
            if(format == null) throw new IOException("No audio track");
            codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME));
            codec.configure(format,null,null,0);
            codec.start();
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            boolean eof=false;
            short[] minute=new short[960000];
            int used=0, seconds=0, phase=0, stalls=0;
            while(!Thread.currentThread().isInterrupted()){
                if (!eof) {
                    int i=codec.dequeueInputBuffer(10000);
                    if(i>=0){
                        int size=extractor.readSampleData(codec.getInputBuffer(i),0);
                        eof=size<0;
                        codec.queueInputBuffer(i,0,Math.max(0,size),eof?0:extractor.getSampleTime(),
                            eof?MediaCodec.BUFFER_FLAG_END_OF_STREAM:0);
                        if(!eof) extractor.advance();
                    }
                }
                int i=codec.dequeueOutputBuffer(info,10000);
                if(i<0){
                    if(++stalls>1000) throw new IOException("Decoder timeout");
                    continue;
                }
                stalls=0;
                if(info.size>0){
                    MediaFormat out=codec.getOutputFormat(i);
                    int rate=out.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                    int channels=out.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                    if(rate<8000 || channels<1 || channels>8 ||
                        (out.containsKey("pcm-encoding") && out.getInteger("pcm-encoding")!=2))
                        throw new IOException("Unsupported PCM");
                    ByteBuffer buf=codec.getOutputBuffer(i).order(ByteOrder.LITTLE_ENDIAN);
                    while(buf.remaining()>=channels*2){
                        int sum=0;
                        for(int ch=0;ch<channels;ch++) sum+=buf.getShort();
                        phase+=16000;
                        while(phase>=rate){
                            phase-=rate;
                            minute[used++]=(short)(sum/channels);
                            if(used==minute.length){
                                sink.accept(minute,seconds);
                                seconds+=60;
                                used=0;
                            }
                        }
                    }
                }
                codec.releaseOutputBuffer(i,false);
                if((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0){
                    if(used>0) sink.accept(Arrays.copyOf(minute,used),seconds);
                    if(seconds+used==0) throw new IOException("Empty");
                    return;
                }
            }
            throw new InterruptedException();
        } finally {
            if(codec!=null) codec.release();
            extractor.release();
        }
    }
}
