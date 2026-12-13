using System;
using System.IO;
using System.Diagnostics;
using System.Text;
using System.Windows.Media;
using System.Windows.Threading;
using System.Threading.Tasks;
using System.Linq;

static class TraceLog {
 internal static string file=Path.Combine(AppDomain.CurrentDomain.BaseDirectory,"WeRadyus.log");
 static object gate=new object();
 internal static void Write(string stage,Exception error=null){
  try{lock(gate){
   string line=DateTimeOffset.Now.ToString("o")+"  "+stage;
   for(var e=error;e!=null;e=e.InnerException){
    line+=" | "+e.GetType().FullName+" HRESULT=0x"+e.HResult.ToString("X8");
    foreach(var f in new StackTrace(e,false).GetFrames()??new StackFrame[0]){
     var m=f.GetMethod();if(m!=null)line+=" > "+m.DeclaringType+"."+m.Name;
    }
   }
   if(File.Exists(file)&&new FileInfo(file).Length>1048576){
    File.Delete(file+".1");File.Move(file,file+".1");
   }
   File.AppendAllText(file,line+Environment.NewLine);
  }}catch(Exception){}
 }
}
class Audio {
 Process child;
 Dispatcher ui=Dispatcher.CurrentDispatcher;
 public Action<string> Notice;
 public double volume=.7;
 public bool failed,opened;
 public void Start(Uri uri,string kind){
  Stop();failed=opened=false;
  TraceLog.Write("OPEN "+kind+" "+uri.Scheme);
  try{
   var p=new Process();
   p.StartInfo=new ProcessStartInfo(Process.GetCurrentProcess().MainModule.FileName,"--audio"){
    UseShellExecute=false,CreateNoWindow=true,RedirectStandardInput=true,RedirectStandardOutput=true
   };
   p.OutputDataReceived+=(s,e)=>{string msg=e.Data;if(msg==null)return;
    ui.BeginInvoke(new Action(()=>{if(child!=p)return;
     TraceLog.Write("PLAYER "+msg);
     if(msg=="OPENED"){opened=true;Notice("In riproduzione");}
     if(msg=="ENDED")Notice("Riproduzione terminata");
     if(msg.StartsWith("ERROR")){failed=true;Notice("Errore audio. Apri Log per i dettagli.");}
    }));
   };
   p.EnableRaisingEvents=true;
   p.Exited+=(s,e)=>ui.BeginInvoke(new Action(()=>{
    TraceLog.Write("EXIT pid="+p.Id+" code=0x"+p.ExitCode.ToString("X8"));
    if(child==p){child=null;failed=true;Notice("Player interrotto. Apri Log per i dettagli.");}
    p.Dispose();
   }));
   p.Start();child=p;TraceLog.Write("START pid="+p.Id);p.BeginOutputReadLine();
   Send(Convert.ToBase64String(Encoding.UTF8.GetBytes(uri.AbsoluteUri)),false);
   Volume(volume);Watch(p);
  }catch(Exception e){TraceLog.Write("START FAILED",e);Stop();failed=true;Notice("Avvio audio fallito. Apri Log.");}
 }
 async void Watch(Process p){
  await Task.Delay(25000);
  if(child==p&&!opened&&!failed){TraceLog.Write("OPEN TIMEOUT");Stop();failed=true;Notice("Timeout del player. Riprova.");}
 }
 public void Send(string cmd,bool log=true){
  if(child==null)return;
  try{if(log)TraceLog.Write("COMMAND "+cmd);child.StandardInput.WriteLine(cmd);}
  catch(Exception e){TraceLog.Write("PIPE",e);Stop();failed=true;Notice("Player non disponibile.");}
 }
 public void Volume(double v){volume=v;Send("V"+(int)(100*v),false);}
 public void Stop(){
  var p=child;child=null;if(p==null)return;
  TraceLog.Write("STOP pid="+p.Id);
  try{p.StandardInput.Close();if(!p.WaitForExit(350))p.Kill();}catch(Exception e){TraceLog.Write("STOP FAILED",e);}
 }
 static void Error(Exception e){
  Console.WriteLine("ERROR "+e.GetType().FullName+" HRESULT=0x"+e.HResult.ToString("X8")+" "+String.Join(" > ",(new StackTrace(e,false).GetFrames()??new StackFrame[0]).Select(f=>f.GetMethod().Name)));
 }
 public static void Worker(){
  try{
   var d=Dispatcher.CurrentDispatcher;
   var mp=new MediaPlayer();
   mp.MediaFailed+=(s,e)=>Error(e.ErrorException??new IOException());
   mp.MediaOpened+=(s,e)=>Console.WriteLine("OPENED");
   mp.MediaEnded+=(s,e)=>Console.WriteLine("ENDED");
   var u=new Uri(Encoding.UTF8.GetString(Convert.FromBase64String(Console.ReadLine())));
   Console.WriteLine("OPEN");mp.Open(u);Console.WriteLine("PLAY");mp.Play();
   Task.Run(()=>{string line;while((line=Console.ReadLine())!=null){
    string cmd=line;
    d.BeginInvoke(new Action(()=>{try{
     if(cmd=="play")mp.Play();
     else if(cmd=="pause")mp.Pause();
     else if(cmd.StartsWith("V"))mp.Volume=int.Parse(cmd.Substring(1))/100.0;
     else if(mp.NaturalDuration.HasTimeSpan)mp.Position=TimeSpan.FromSeconds(Math.Max(0,Math.Min(mp.NaturalDuration.TimeSpan.TotalSeconds,mp.Position.TotalSeconds+int.Parse(cmd))));
    }catch(Exception ex){Error(ex);}}));
   }d.BeginInvokeShutdown(DispatcherPriority.Send);});
   Dispatcher.Run();mp.Close();
  }catch(Exception e){Error(e);Environment.ExitCode=2;}
 }
}
