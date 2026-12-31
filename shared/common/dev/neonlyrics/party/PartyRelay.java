package dev.neonlyrics.party;

import java.io.*;
import java.net.*;
import java.util.*;
import javax.net.ssl.*;

/** Minimal MQTT 3.1.1 clean session. One exact subscription and no retained messages. */
final class PartyRelay implements AutoCloseable {
    private final SSLSocket socket;
    private final DataInputStream input;
    private final DataOutputStream output;
    private final String topic;
    PartyRelay(String room) throws Exception {
        topic="spotifycraft/v19/"+room;
        socket=(SSLSocket)SSLSocketFactory.getDefault().createSocket();
        try {
            SSLParameters params=socket.getSSLParameters();
            params.setEndpointIdentificationAlgorithm("HTTPS");socket.setSSLParameters(params);
            socket.connect(new InetSocketAddress("broker.emqx.io",8883),6500);
            socket.setSoTimeout(8000);socket.startHandshake();
            input=new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            output=new DataOutputStream(socket.getOutputStream());
            var buffer=new ByteArrayOutputStream();var out=new DataOutputStream(buffer);
            out.writeUTF("MQTT");out.writeByte(4);out.writeByte(2);out.writeShort(30);
            out.writeUTF("sc"+UUID.randomUUID().toString().replace("-","").substring(0,20));
            packet(16,buffer.toByteArray());
            if(!Arrays.equals(read(32),new byte[]{0,0}))throw new IOException("Connect rejected");
            buffer.reset();out.writeShort(1);out.writeUTF(topic);out.writeByte(0);
            packet(130,buffer.toByteArray());
            if(!Arrays.equals(read(144),new byte[]{0,1,0}))throw new IOException("Subscribe rejected");
            socket.setSoTimeout(26000);
        } catch(Exception e){socket.close();throw e;}
    }
    private synchronized void packet(int header,byte[] body)throws IOException{
        output.writeByte(header);
        int n=body.length;
        do {int b=n%128;n/=128;output.writeByte(n==0?b:b|128);}while(n!=0);
        output.write(body);output.flush();
    }
    private byte[] read(int expected)throws IOException{
        if(input.readUnsignedByte()!=expected)throw new IOException("Unexpected packet");
        int size=0;
        for(int shift=0;shift<=7;shift+=7){
            int b=input.readUnsignedByte();
            size|=(b&127)<<shift;
            if(b<128&&size<=6144){
                byte[] data=new byte[size];input.readFully(data);return data;
            }
        }
        throw new IOException("Invalid packet size");
    }
    void publish(byte[] data)throws IOException{
        var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);
        out.writeUTF(topic);out.write(data);packet(48,bytes.toByteArray());
    }
    byte[] receive()throws IOException{
        var in=new DataInputStream(new ByteArrayInputStream(read(48)));
        if(!in.readUTF().equals(topic))throw new IOException("Wrong topic");
        return in.readAllBytes();
    }
    public void close(){try{socket.close();}catch(IOException ignored){}}
}
