package org.grimmoir.luneralite;

import java.io.*;
import java.security.*;
import java.util.zip.*;

/** Bounded single-DEX delta. Only the normal APK verifier can authorize installation. */
final class ApkPatch {
  static final int LIMIT = 1048576;
  private static final int DEX_LIMIT = 2 * LIMIT;

  static String digest(byte[] data) throws GeneralSecurityException {
    return hex(MessageDigest.getInstance("SHA-256").digest(data));
  }

  private static int size(DataInputStream in, int limit) throws IOException {
    int n = in.readInt();
    if(n < 0 || n > limit) throw new IOException("Patch length");
    return n;
  }

  private static void copy(InputStream in,OutputStream out,int length) throws IOException {
    byte[] buf = new byte[8192];
    while(length>0){
      int n=in.read(buf,0,Math.min(length,buf.length));
      if(n<=0)throw new EOFException();
      out.write(buf,0,n);
      length-=n;
    }
  }

  private static byte[] baseDex(File base) throws IOException {
    try(ZipFile apk=new ZipFile(base)){
      ZipEntry entry=apk.getEntry("classes.dex");
      if(entry==null || entry.getSize()<1 || entry.getSize()>DEX_LIMIT) throw new IOException();
      byte[] bytes=new byte[(int)entry.getSize()];
      try(DataInputStream in=new DataInputStream(apk.getInputStream(entry))){
        in.readFully(bytes);
      }
      return bytes;
    }
  }

  static void apply(File base, byte[] patch, int from, int to, File tmp, int targetSize,
      String expected) throws Exception {
    if(patch.length>=targetSize || targetSize>LIMIT || to<=from) throw new IOException();
    MessageDigest sha=MessageDigest.getInstance("SHA-256");
    try(InputStream app=new FileInputStream(base)){
      byte[] block=new byte[16384];
      int n;
      while((n=app.read(block))!=-1)sha.update(block,0,n);
    }
    try(DataInputStream in=new DataInputStream(new BufferedInputStream(
        new GZIPInputStream(new ByteArrayInputStream(patch),8192)))){
      if(in.readInt()!=0x4c445031 || in.readInt()!=from || in.readInt()!=to)
        throw new IOException("Wrong build");
      byte[] source=new byte[32];
      in.readFully(source);
      if(!MessageDigest.isEqual(source,sha.digest()))throw new IOException("Different APK");
      byte[] dex=baseDex(base);
      int head=size(in,targetSize), compressed=size(in,targetSize-head);
      int remaining=size(in,DEX_LIMIT);
      try(DigestOutputStream out=new DigestOutputStream(new FileOutputStream(tmp),sha)){
        copy(in,out,head);
        Deflater deflater=new Deflater(6,true);
        try{
          DeflaterOutputStream zip=new DeflaterOutputStream(out,deflater,16384);
          int commands=0;
          while(remaining>0){
            if(++commands>65536)throw new IOException();
            int op=in.readInt();
            if(op==0 || op>remaining || op< -remaining)throw new IOException();
            if(op>0)zip.write(dex,size(in,dex.length-op),op);
            else copy(in,zip,-op);
            remaining-=Math.abs(op);
          }
          zip.finish();
          if(deflater.getBytesWritten()!=compressed) throw new IOException("Different compressor");
        }finally{deflater.end();}
        copy(in,out,targetSize-head-compressed);
        if(in.read()!=-1)throw new IOException();
      }
    }
    if(tmp.length()!=targetSize || !hex(sha.digest()).equals(expected))throw new IOException("Patch mismatch");
  }

  static String hex(byte[] hash){
    StringBuilder s=new StringBuilder("sha256:");
    for(byte b:hash)s.append(String.format(java.util.Locale.US,"%02x",b & 255));
    return s.toString();
  }
}
