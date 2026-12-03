package ru.fasadmaster.calc;
import android.app.*;import android.os.*;import android.content.*;import android.net.Uri;import android.webkit.*;
public class MainActivity extends Activity {
ValueCallback<Uri[]> cb; WebView w;
public void onCreate(Bundle b){super.onCreate(b);w=new WebView(this);setContentView(w);w.getSettings().setJavaScriptEnabled(true);w.getSettings().setDomStorageEnabled(true);w.getSettings().setAllowFileAccess(true);w.setWebViewClient(new WebViewClient(){public boolean shouldOverrideUrlLoading(WebView v,String url){if(url.startsWith("https://")){startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));return true;}return false;}});w.setWebChromeClient(new WebChromeClient(){public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> c,FileChooserParams p){if(cb!=null)cb.onReceiveValue(null);cb=c;try{startActivityForResult(p.createIntent(),10);}catch(Exception e){cb.onReceiveValue(null);cb=null;}return true;}});w.loadUrl("file:///android_asset/index.html");}
protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==10&&cb!=null){cb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(c,d));cb=null;}}
}