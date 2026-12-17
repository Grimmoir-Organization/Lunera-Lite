import java.net.*;
public class Probe {
 public static void main(String[] args) {
  for(String s:args)try{
    HttpURLConnection c=(HttpURLConnection)new URL(s).openConnection();
    c.setConnectTimeout(15000);c.setReadTimeout(15000);
    System.out.println("Result "+s+" "+c.getResponseCode()+" "+c.getHeaderField("X-RateLimit-Remaining")+" "+c.getContentLength());
    if(c.getResponseCode()>=400)System.out.println(new java.io.BufferedReader(new java.io.InputStreamReader(c.getErrorStream())).readLine());
    c.disconnect();
  }catch(Exception e){e.printStackTrace();}
 }
}
