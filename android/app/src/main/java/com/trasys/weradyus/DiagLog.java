package com.trasys.weradyus;
import android.content.*;import androidx.core.content.FileProvider;import java.io.*;import java.text.*;import java.util.*;
public final class DiagLog{
 private static final Object L=new Object(); private static final long MAX=1024*1024;
 public static File file(Context c){return new File(c.getFilesDir(),"weradyus-diagnostic.log");}
 public static void d(Context c,String area,String msg){synchronized(L){try{File f=file(c);if(f.length()>MAX){File old=new File(c.getFilesDir(),"weradyus-diagnostic.old.log");old.delete();f.renameTo(old);}String ts=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS",Locale.US).format(new Date());try(FileWriter w=new FileWriter(file(c),true)){w.write(ts+" ["+area+"] "+msg.replace('\n',' ')+'\n');}}catch(Exception ignored){}}}
 private static String readFile(Context c)throws java.io.IOException{try(java.io.InputStream in=new java.io.FileInputStream(file(c))){return new String(CompatIo.readAll(in));}}
 public static String read(Context c){try{return file(c).exists()?readFile(c):"(log vuoto / empty log)";}catch(Exception e){return e.toString();}}
 public static void clear(Context c){file(c).delete();new File(c.getFilesDir(),"weradyus-diagnostic.old.log").delete();d(c,"DIAG","log cleared");}
 public static void share(Context c){try{File f=file(c);android.net.Uri u=FileProvider.getUriForFile(c,c.getPackageName()+".files",f);Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_STREAM,u);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);c.startActivity(Intent.createChooser(i,"WeRadyus diagnostic log"));}catch(Exception e){d(c,"DIAG","share error "+e);}}
}
