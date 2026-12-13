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
 public string name, url, detail;
 public bool feed, episode;
 public override string ToString(){return name+(String.IsNullOrEmpty(detail)?"":"    ·    "+detail);}
}
class WeRadyus:Window {
 static string root=AppDomain.CurrentDomain.BaseDirectory;
 string fav=Path.Combine(root,"preferiti.json"), folder=Path.Combine(root,"Download");
 JavaScriptSerializer json=new JavaScriptSerializer();
 Audio player=new Audio();
 ListBox list=new ListBox();
 TextBox input=new TextBox();
 TextBlock status=new TextBlock(), now=new TextBlock();
 List<Entry> favorites=new List<Entry>();
 int revision;
 bool busy;
 [STAThread] static void Main(string[] args){
 if(args.Contains("--audio")){Audio.Worker();return;}
 TraceLog.Write("SESSION 0.1.2 OS="+Environment.OSVersion.Version+" CLR="+Environment.Version+" x64="+Environment.Is64BitProcess);
 AppDomain.CurrentDomain.UnhandledException+=(s,e)=>TraceLog.Write("FATAL",e.ExceptionObject as Exception);
 ServicePointManager.SecurityProtocol=SecurityProtocolType.Tls12;
 var app = new Application(); app.DispatcherUnhandledException+=(s,e)=>TraceLog.Write("UI FATAL",e.Exception); var window = new WeRadyus();
 if(args.Contains("--smoke-test")) window.ContentRendered += async (s,e) => await window.Probe();
 app.Run(window);TraceLog.Write("CLOSE");
 }
 Brush ColorOf(string s){return (Brush)new BrushConverter().ConvertFromString(s);}
 Button Btn(Panel p,string title,Action click){
 var b=new Button{Content=title,Padding=new Thickness(13,8,13,8),Margin=new Thickness(0,4,7,4),Background=ColorOf("#193950"),Foreground=Brushes.White,BorderThickness=new Thickness(0)};
 b.Click+=(s,e)=>click();p.Children.Add(b);return b;
 }
 static int Bitrate(Dictionary<string,object> d){int n;return int.TryParse(Field(d,"bitrate"),out n)?n:0;}
 ComboBox country=new ComboBox(),continent=new ComboBox(),genre=new ComboBox();
 CheckBox hq=new CheckBox{Content="HQ  ≥ 256 kbps",Foreground=Brushes.White,VerticalAlignment=VerticalAlignment.Center,Margin=new Thickness(8)};
 bool podcast;
 Button radioBtn,podBtn;
 static string Code(ComboBox b){var a=Convert.ToString(b.SelectedItem).Split('|');return a.Length>1?a[1].Trim():"";}
 string[] areas={"AD AL AT AX BA BE BG BY CH CY CZ DE DK EE ES FI FO FR GB GG GI GR HR HU IE IM IS IT JE LI LT LU LV MC MD ME MK MT NL NO PL PT RO RS RU SE SI SJ SK SM UA VA","AG AI AW BB BL BM BQ BS BZ CA CR CU CW DM DO GD GL GP GT HN HT JM KN KY LC MF MQ MS MX NI PA PM PR SV SX TC TT US VC VG VI","AR BO BR CL CO EC FK GF GY PE PY SR UY VE","AE AF AM AZ BD BH BN BT CN GE HK ID IL IN IQ IR JO JP KG KH KP KR KW KZ LA LB LK MM MN MO MV MY NP OM PH PK PS QA SA SG SY TH TJ TL TM TR TW UZ VN YE","AO BF BI BJ BW CD CF CG CI CM CV DJ DZ EG EH ER ET GA GH GM GN GQ GW KE KM LR LS LY MA MG ML MR MU MW MZ NA NE NG RE RW SC SD SH SL SN SO SS ST SZ TD TG TN TZ UG YT ZA ZM ZW","AS AU CK FJ FM GU KI MH MP NC NF NR NU NZ PF PG PN PW SB TK TO TV UM VU WF WS"};
 void Countries(){
 var codes=(continent.SelectedIndex<1?String.Join(" ",areas):areas[continent.SelectedIndex-1]).Split(' ');
 var names=new List<string>();
 foreach(var code in codes){try{names.Add(new System.Globalization.RegionInfo(code).DisplayName+" | "+code);}catch(ArgumentException){names.Add(code+" | "+code);}}
 names.Sort();names.Insert(0,podcast?"Mercato Italia":"Tutti i Paesi");country.ItemsSource=names;country.SelectedIndex=0;
 }
 void Mode(bool pod){
 ++revision;podcast=pod;list.ItemsSource=null;input.Clear();
 radioBtn.Background=ColorOf(pod?"#0D1D2B":"#005879");podBtn.Background=ColorOf(pod?"#005879":"#0D1D2B");
 genre.ItemsSource=pod?new[]{"Tutte le categorie","Arte | Arts","Economia | Business","Commedia | Comedy","Formazione | Education","Storia | History","Musica | Music","Notizie | News","Scienza | Science","Società e cultura | Society & Culture","Sport | Sports","Tecnologia | Technology","True Crime | True Crime"}:new[]{"Tutti i generi","Pop | pop","Rock | rock","Dance | dance","House | house","Deep House | deep house","Techno | techno","Trance | trance","Jazz | jazz","Blues | blues","Classica | classical","Country | country","Reggae | reggae","Hip Hop | hip hop","80s | 80s","90s | 90s"};
 genre.SelectedIndex=0;continent.SelectedIndex=0;Countries();hq.Visibility=pod?Visibility.Collapsed:Visibility.Visible;
 status.Text=pod?"Cerca un titolo o un argomento, oppure incolla un URL RSS.":"Cerca per nome o seleziona Paese, genere e qualità.";
 input.ToolTip=status.Text;
 }
 async Task Probe(){
 try{
 Mode(true);if(genre.Items.Count!=13)throw new Exception("categories");
 Mode(false);if(genre.Items.Count!=16||country.Items.Count<100)throw new Exception("countries");
 foreach(bool ep in new[]{false,true}){
 ShowRows(new[]{new Entry{name="probe",url="http://127.0.0.1:1/unavailable",episode=ep}},"probe");list.SelectedIndex=0;OpenItem();
 await Task.Delay(1800);player.Stop();
 }
 await Task.Delay(350);TraceLog.Write("PROBE OK");
 }catch(Exception e){TraceLog.Write("TEST FAILED",e);Environment.ExitCode=3;}finally{Close();}
 }
 WebClient Client(){
 var c=new WebClient();c.Encoding=System.Text.Encoding.UTF8;c.Headers["User-Agent"]="WeRadyus/0.1.2 (Windows)";return c;
 }
 Entry selected {get{return list.SelectedItem as Entry;}}
 void ShowRows(IEnumerable<Entry> items,string title){
 var rows=items.ToList();list.ItemsSource=rows;status.Text=title+"   /   "+rows.Count;
 }
 static string Field(Dictionary<string,object> d,string key){return d.ContainsKey(key)?Convert.ToString(d[key]):"";}
 static bool Valid(string s){Uri u;return Uri.TryCreate(s,UriKind.Absolute,out u)&&(u.Scheme=="http"||u.Scheme=="https");}
 async void Search(bool podcasts){
 int id=++revision;status.Text="Ricerca in corso...";
 string term=input.Text.Trim();
 if(podcasts&&Valid(term)){ShowRows(new[]{new Entry{name="Feed RSS",url=term,feed=true}},"RSS");list.SelectedIndex=0;OpenItem();return;}
 string q=Uri.EscapeDataString(term);
 string cc=Code(country),tag=Code(genre);bool quality=hq.IsChecked==true;
 if(cc==""&&continent.SelectedIndex>0){status.Text="Seleziona un Paese del continente.";return;}
 if(podcasts&&q==""){status.Text="Inserisci il nome di un podcast.";return;}
 string url=podcasts?"https://itunes.apple.com/search?media=podcast&entity=podcast&limit=50&country="+(cc==""?"IT":cc)+"&term="+q:
 "https://de1.api.radio-browser.info/json/stations/search?hidebroken=true&limit=100&order=votes&reverse=true&"+"name="+q+"&name_exact=false&countrycode="+cc+"&tag="+Uri.EscapeDataString(tag);
 try{using(var c=Client()){
 string data=await c.DownloadStringTaskAsync(url);if(id!=revision)return;
 object obj=json.DeserializeObject(data);
 if(podcasts)obj=((Dictionary<string,object>)obj)["results"];
 var rows=((object[])obj).Cast<Dictionary<string,object>>().Where(d=>podcasts?(tag==""||Field(d,"primaryGenreName").IndexOf(tag,StringComparison.OrdinalIgnoreCase)>=0):(!quality||Bitrate(d)>=256)).Select(d=>new Entry{detail=podcasts?Field(d,"artistName"):Field(d,"countrycode")+"   "+Field(d,"codec")+"   "+Bitrate(d)+" kbps",name=Field(d,podcasts?"collectionName":"name").Trim(),url=Field(d,podcasts?"feedUrl":"url_resolved"),feed=podcasts}).Where(x=>Valid(x.url));
 ShowRows(rows,podcasts?"Podcast":"Radio");
 }}catch(Exception ex){if(id==revision)status.Text=ex.Message;}
 }
 async void OpenItem(){
 var x=selected;if(x==null)return;
 if(!x.feed){try{now.Text=x.name;status.Text="Connessione...";
 player.Start(new Uri(x.url),x.episode?"PODCAST":Valid(x.url)?"RADIO":"OFFLINE");}
 catch(Exception ex){TraceLog.Write("OPEN FAILED",ex);status.Text="Errore player. Apri Log.";}return;}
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
 Title="WeRadyus   /   Windows 0.1.2 Beta";Width=930;Height=660;MinWidth=740;MinHeight=610;
 Background=ColorOf("#06111D");Foreground=Brushes.White;FontSize=15;
 Directory.CreateDirectory(folder);
 var dock=new DockPanel{Margin=new Thickness(24)};Content=dock;
 var top=new StackPanel();DockPanel.SetDock(top,Dock.Top);dock.Children.Add(top);
 var header=new WrapPanel();top.Children.Add(header);
 ImageSource mark=null;try{mark=System.Windows.Media.Imaging.BitmapFrame.Create(new Uri(Path.Combine(root,"WeRadyus.ico")));Icon=mark;}catch(Exception ex){TraceLog.Write("ICON",ex);}
 header.Children.Add(new Image{Source=mark,Width=54,Height=54,Margin=new Thickness(0,0,12,0)});
 header.Children.Add(new TextBlock{Text="WeRadyus",VerticalAlignment=VerticalAlignment.Center,FontSize=30,FontWeight=FontWeights.Bold,Foreground=ColorOf("#00C8FF"),Margin=new Thickness(0,0,28,0)});
 radioBtn=Btn(header,"Radio",()=>Mode(false));podBtn=Btn(header,"Podcast",()=>Mode(true));
 var bar=new DockPanel{Margin=new Thickness(0,12,0,6)};top.Children.Add(bar);
 var searchBtn=Btn(bar,"Cerca",()=>Search(podcast));DockPanel.SetDock(searchBtn,Dock.Right);
 input.KeyDown+=(s,e)=>{if(e.Key==System.Windows.Input.Key.Enter)Search(podcast);};
 input.Margin=new Thickness(0,4,8,4);input.Padding=new Thickness(10,6,8,6);input.Background=ColorOf("#0D1D2B");input.Foreground=Brushes.White;input.BorderBrush=ColorOf("#00C8FF");bar.Children.Add(input);
 var filters=new WrapPanel();top.Children.Add(filters);
 foreach(var box in new[]{continent,country,genre}){box.Width=174;box.Padding=new Thickness(7);box.Margin=new Thickness(0,3,7,3);filters.Children.Add(box);}
 continent.ItemsSource=new[]{"Tutti i continenti","Europa","Nord America","Sud America","Asia","Africa","Oceania"};
 continent.SelectionChanged+=(s,e)=>Countries();country.IsTextSearchEnabled=true;filters.Children.Add(hq);
 var tabs=header;
 Btn(tabs,"Preferiti",()=>{revision++;ShowRows(favorites.Where(i=>(i.feed||i.episode)==podcast&&i.name.IndexOf(input.Text.Trim(),StringComparison.OrdinalIgnoreCase)>=0),"Preferiti");});
 Btn(tabs,"Download",()=>{revision++;ShowRows(Directory.GetFiles(folder,"*.mp3").Select(p=>new Entry{name=Path.GetFileNameWithoutExtension(p),url=new Uri(p).AbsoluteUri}),"Offline");});
 Btn(tabs,"Apri cartella",()=>System.Diagnostics.Process.Start("explorer.exe", "\""+folder+"\""));
 status.Margin=new Thickness(0,10,0,10);status.TextWrapping=TextWrapping.Wrap;top.Children.Add(status);
 Mode(false);
 try{if(File.Exists(fav))favorites=json.Deserialize<List<Entry>>(File.ReadAllText(fav))??favorites;}catch(Exception){status.Text="Preferiti illeggibili.";}
 var bottom=new StackPanel();DockPanel.SetDock(bottom,Dock.Bottom);dock.Children.Add(bottom);
 var actions=new WrapPanel();bottom.Children.Add(actions);
 Btn(actions,"Apri / Ascolta",OpenItem);Btn(actions,"+ / - Preferiti",Toggle);Btn(actions,"Scarica episodio MP3",Download);
 now.Text="Seleziona una stazione o un episodio";now.Foreground=ColorOf("#00C8FF");now.TextTrimming=TextTrimming.CharacterEllipsis;now.Margin=new Thickness(0,10,0,6);bottom.Children.Add(now);
 var controls=new WrapPanel();bottom.Children.Add(controls);
 Btn(controls,"Play",()=>{if(player.failed||!player.opened)OpenItem();else player.Send("play");});
 Btn(controls,"Pausa",()=>player.Send("pause"));Btn(controls,"Stop",()=>{player.Stop();player.opened=false;now.Text="Riproduzione interrotta";});
 Btn(controls,"-10 s",()=>player.Send("-10"));Btn(controls,"+10 s",()=>player.Send("10"));
 var volume=new Slider{Minimum=0,Maximum=1,Value=.7,Width=135,VerticalAlignment=VerticalAlignment.Center,ToolTip="Volume"};controls.Children.Add(volume);volume.ValueChanged+=(s,e)=>player.Volume(volume.Value);
 Btn(controls,"Apri log",()=>System.Diagnostics.Process.Start("explorer.exe","/select,\""+TraceLog.file+"\""));
 player.Notice=m=>status.Text=m;Closing+=(s,e)=>player.Stop();
 var style=new Style(typeof(ListBoxItem));style.Setters.Add(new Setter(Control.PaddingProperty,new Thickness(10,9,10,9)));list.ItemContainerStyle=style;
 list.Background=ColorOf("#0D1D2B");list.Foreground=Brushes.White;list.BorderThickness=new Thickness(0);list.Padding=new Thickness(9);list.FontSize=17;
 list.MouseDoubleClick+=(s,e)=>OpenItem();dock.Children.Add(list);
 }
}
