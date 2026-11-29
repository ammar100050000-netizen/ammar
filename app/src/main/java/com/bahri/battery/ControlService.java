package com.bahri.battery;
import java.io.*;
import java.util.concurrent.TimeUnit;
public final class ControlService extends IControl.Stub {
 public ControlService() {}
 @Override public int uid(){return android.os.Process.myUid();}
 @Override public void destroy(){System.exit(0);}
 @Override public String stopApp(String pkg,int user){
 java.lang.Process p=null;
 try{
 p=new ProcessBuilder(CommandPolicy.stop(pkg,user)).redirectErrorStream(true).start();
 if(!p.waitFor(5,TimeUnit.SECONDS)){p.destroyForcibly();return "ERROR: timeout";}
 ByteArrayOutputStream buf=new ByteArrayOutputStream();
 try(InputStream in=p.getInputStream()){byte[] b=new byte[512];int n;while((n=in.read(b))!=-1)buf.write(b,0,n);}
 String result=buf.toString("UTF-8").trim();
 return p.exitValue()==0 && result.isEmpty()?"OK":"ERROR: "+result+" ("+p.exitValue()+")";
 }catch(Exception e){return "ERROR: "+e.getMessage();}finally{if(p!=null&&p.isAlive())p.destroyForcibly();}
 }
}