import org.grimmoir.lunera.core.updater.LiteReleaseTls;
import java.net.*;
import java.io.*;
public class Probe {
 public static void main(String[] args) throws Exception {
  for(String s:args) {
    HttpURLConnection c=LiteReleaseTls.open(new URL(s),new FileInputStream("/data/local/tmp/roots.pem"));
    System.out.println("Result "+s+" "+c.getResponseCode());
    if(c.getResponseCode()!=200)throw new IOException("Failed to download");
    try(InputStream input=c.getInputStream();FileOutputStream out=new FileOutputStream("/data/local/tmp/probe.bin")){
      byte[] data=new byte[32768];int n;
      while((n=input.read(data))!=-1)out.write(data,0,n);
    }
    c.disconnect();
  }
 }
}
