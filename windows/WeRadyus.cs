using System;
using System.IO;
using System.Linq;
using System.Net;
using System.Collections.Generic;
using System.Threading.Tasks;
using System.Windows;
using System.Windows.Media;
using System.Windows.Controls;
using System.Xml;
using System.Xml.Linq;
using System.Web.Script.Serialization;

public class Entry {
 public string name, url;
 public bool feed, episode;
 public override string ToString(){return (feed?"Podcast    /    ":"")+name;}
}
class WeRadyus:Window {
 static string root=AppDomain.CurrentDomain.BaseDirectory;
 string fav=Path.Combine(root,"preferiti.json"), folder=Path.Combine(root,"Download");
 JavaScriptSerializer json=new JavaScriptSerializer();
 MediaPlayer player=new MediaPlayer();
 ListBox list=new ListBox();
 TextBox input=new TextBox();
 TextBlock status=new TextBlock(), now=new TextBlock();
 List<Entry> favorites=new List<Entry>();
 int revision;
 bool busy;
 [STAThread] static void Main(string[] args){
 ServicePointManager.SecurityProtocol=SecurityProtocolType.Tls12;
 var app = new Application(); var window = new WeRadyus();
 if(args.Contains("--smoke-test")) window.ContentRendered += (s,e) => window.Close();
 app.Run(window);
 }
 Brush ColorOf(string s){return (Brush)new BrushConverter().ConvertFromString(s);}
 Button Btn(Panel p,string title,Action click){
 var b=new Button{Content=title,Padding=new Thickness(13,8,13,8),Margin=new Thickness(0,4,7,4),Background=ColorOf("#193950"),Foreground=Brushes.White,BorderThickness=new Thickness(0)};
 b.Click+=(s,e)=>click();p.Children.Add(b);return b;
 }
 WebClient Client(){
 var c=new WebClient();c.Encoding=System.Text.Encoding.UTF8;c.Headers["User-Agent"]="WeRadyus/0.1 (Windows)";return c;
 }
 Entry selected {get{return list.SelectedItem as Entry;}}
 void ShowRows(IEnumerable<Entry> items,string title){
 var rows=items.ToList();list.ItemsSource=rows;status.Text=title+"   /   "+rows.Count;
 }
 static string Field(Dictionary<string,object> d,string key){return d.ContainsKey(key)?Convert.ToString(d[key]):"";}
 static bool Valid(string s){Uri u;return Uri.TryCreate(s,UriKind.Absolute,out u)&&(u.Scheme=="http"||u.Scheme=="https");}
 async void Search(bool podcasts){
 int id=++revision;status.Text="Ricerca in corso...";
 string q=Uri.EscapeDataString(input.Text.Trim());
 if(podcasts&&q==""){status.Text="Inserisci il nome di un podcast.";return;}
 string url=podcasts?"https://itunes.apple.com/search?media=podcast&entity=podcast&limit=50&country=IT&term="+q:
 "https://de1.api.radio-browser.info/json/stations/search?hidebroken=true&limit=100&order=votes&reverse=true&"+(q==""?"countrycode=IT":"name="+q);
 try{using(var c=Client()){
 string data=await c.DownloadStringTaskAsync(url);if(id!=revision)return;
 object obj=json.DeserializeObject(data);
 if(podcasts)obj=((Dictionary<string,object>)obj)["results"];
 var rows=((object[])obj).Cast<Dictionary<string,object>>().Select(d=>new Entry{name=Field(d,podcasts?"collectionName":"name").Trim(),url=Field(d,podcasts?"feedUrl":"url_resolved"),feed=podcasts}).Where(x=>Valid(x.url));
 ShowRows(rows,podcasts?"Podcast":"Radio");
 }}catch(Exception ex){if(id==revision)status.Text=ex.Message;}
 }
 async void OpenItem(){
 var x=selected;if(x==null)return;
 if(!x.feed){player.Open(new Uri(x.url));player.Play();now.Text=x.name;return;}
 int id=++revision;status.Text="Caricamento episodi...";
 try{using(var c=Client()){
 byte[] data=await c.DownloadDataTaskAsync(x.url);if(id!=revision)return;
 using(var reader=XmlReader.Create(new MemoryStream(data),new XmlReaderSettings{DtdProcessing=DtdProcessing.Ignore,XmlResolver=null,MaxCharactersInDocument=24000000})){
 var doc=XDocument.Load(reader);
 ShowRows(doc.Descendants("item").Where(i=>i.Element("enclosure")!=null).Select(i=>new Entry{episode=true,name=(string)i.Element("title")??"Episodio",url=(string)i.Element("enclosure").Attribute("url")}).Where(i=>Valid(i.url)),x.name);
 }
 }}catch(Exception ex){if(id==revision)status.Text=ex.Message;}
 }
 async void Download(){
 var x=selected;if(busy)return;
 if(x==null||!x.episode||!Valid(x.url)){status.Text="Seleziona un episodio MP3 online.";return;}
 string name=String.Join("_",x.name.Split(Path.GetInvalidFileNameChars()));
 string path=Path.Combine(folder,"WR-"+name.Substring(0,Math.Min(65,name.Length))+"-"+Guid.NewGuid().ToString("N").Substring(0,6)+".mp3");
 busy=true;status.Text="Download in corso...";
 try{using(var c=Client()){
 c.Headers["Accept"]="audio/mpeg";
 using(var stream=await c.OpenReadTaskAsync(new Uri(x.url))){
 string mime=c.ResponseHeaders["Content-Type"]??"";
 if(!mime.StartsWith("audio/mpeg")&&!mime.StartsWith("audio/mp3"))throw new Exception("Formato non supportato per il download.");
 using(var f=File.Create(path+".part")){
 byte[] buf=new byte[65536];int n;
 while((n=await stream.ReadAsync(buf,0,buf.Length))>0){
 if(f.Length+n>512L*1024*1024)throw new Exception("Superato il limite di 512 MB.");
 await f.WriteAsync(buf,0,n);}
 if(f.Length==0)throw new Exception("File vuoto.");
 }}
 File.Move(path+".part",path);status.Text="Episodio salvato in Download.";
 }}catch(Exception ex){status.Text=ex.Message;}finally{busy=false;try{File.Delete(path+".part");}catch(IOException){}}
 }
 void Toggle(){
 var x=selected;if(x==null||!Valid(x.url))return;
 var copy=favorites.Where(i=>i.url!=x.url).ToList();
 if(copy.Count==favorites.Count)copy.Add(x);
 try{File.WriteAllText(fav,json.Serialize(copy));favorites=copy;status.Text="Preferiti aggiornati. Premi Preferiti per vedere la lista.";}catch(Exception e){status.Text=e.Message;}
 }
 WeRadyus(){
 Title="WeRadyus   /   Windows 0.1.1 Beta";Width=930;Height=660;MinWidth=740;MinHeight=510;
 Background=ColorOf("#091826");Foreground=Brushes.White;FontSize=15;
 Directory.CreateDirectory(folder);
 var dock=new DockPanel{Margin=new Thickness(24)};Content=dock;
 var top=new StackPanel();DockPanel.SetDock(top,Dock.Top);dock.Children.Add(top);
 top.Children.Add(new TextBlock{Text="WeRadyus",FontSize=32,FontWeight=FontWeights.Bold,Foreground=ColorOf("#56E5CA")});
 input.Margin=new Thickness(0,15,0,6);input.Padding=new Thickness(8);input.ToolTip="Nome radio o podcast. Lascia vuoto per le radio italiane.";top.Children.Add(input);
 var tabs=new WrapPanel();top.Children.Add(tabs);
 Btn(tabs,"Cerca radio",()=>Search(false)).IsDefault=true;Btn(tabs,"Cerca podcast",()=>Search(true));
 Btn(tabs,"Preferiti",()=>{revision++;ShowRows(favorites,"Preferiti");});
 Btn(tabs,"Download",()=>{revision++;ShowRows(Directory.GetFiles(folder,"*.mp3").Select(p=>new Entry{name=Path.GetFileNameWithoutExtension(p),url=new Uri(p).AbsoluteUri}),"Offline");});
 Btn(tabs,"Apri cartella",()=>System.Diagnostics.Process.Start("explorer.exe", "\""+folder+"\""));
 status.Margin=new Thickness(0,10,0,10);status.TextWrapping=TextWrapping.Wrap;top.Children.Add(status);
 status.Text="Cerca per nome o premi Cerca radio per le stazioni italiane.";
 try{if(File.Exists(fav))favorites=json.Deserialize<List<Entry>>(File.ReadAllText(fav))??favorites;}catch(Exception){status.Text="Preferiti illeggibili.";}
 var bottom=new StackPanel();DockPanel.SetDock(bottom,Dock.Bottom);dock.Children.Add(bottom);
 var actions=new WrapPanel();bottom.Children.Add(actions);
 Btn(actions,"Apri / Ascolta",OpenItem);Btn(actions,"+ / - Preferiti",Toggle);Btn(actions,"Scarica episodio MP3",Download);
 now.Text="Seleziona una stazione o un episodio";now.Foreground=ColorOf("#56E5CA");now.TextTrimming=TextTrimming.CharacterEllipsis;now.Margin=new Thickness(0,10,0,6);bottom.Children.Add(now);
 var controls=new WrapPanel();bottom.Children.Add(controls);
 Btn(controls,"Play",player.Play);Btn(controls,"Pausa",player.Pause);Btn(controls,"Stop",()=>{player.Close();now.Text="Riproduzione interrotta";});
 Btn(controls,"-15 s",()=>Seek(-15));Btn(controls,"+30 s",()=>Seek(30));
 var volume=new Slider{Minimum=0,Maximum=1,Value=.7,Width=135,VerticalAlignment=VerticalAlignment.Center,ToolTip="Volume"};controls.Children.Add(volume);player.Volume=.7;volume.ValueChanged+=(s,e)=>player.Volume=volume.Value;
 player.MediaFailed+=(s,e)=>now.Text="Audio non disponibile o formato non supportato.";
 list.Background=ColorOf("#102637");list.Foreground=Brushes.White;list.BorderThickness=new Thickness(0);list.Padding=new Thickness(9);list.FontSize=17;
 list.MouseDoubleClick+=(s,e)=>OpenItem();dock.Children.Add(list);
 }
 void Seek(int seconds){if(player.NaturalDuration.HasTimeSpan)player.Position=TimeSpan.FromSeconds(Math.Max(0,Math.Min(player.NaturalDuration.TimeSpan.TotalSeconds,player.Position.TotalSeconds+seconds)));}
}
