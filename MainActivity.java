package ru.fasadmaster.calc;
import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.webkit.*;
import android.provider.MediaStore;
import android.util.Base64;
import android.widget.Toast;
import java.io.OutputStream;

public class MainActivity extends Activity {
    ValueCallback<Uri[]> cb;
    WebView w;
    public void onCreate(Bundle b){
        super.onCreate(b);
        w=new WebView(this);setContentView(w);
        w.getSettings().setJavaScriptEnabled(true);
        w.getSettings().setDomStorageEnabled(true);
        w.getSettings().setAllowFileAccess(true);
        w.addJavascriptInterface(new ReportBridge(),"AndroidReport");
        w.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView v,String url){
                if(url.equals("file:///android_asset/index.html"))return false;
                if(url.startsWith("https://"))try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){notifyUser("Не удалось открыть ссылку");}
                return true;
            }
        });
        w.setWebChromeClient(new WebChromeClient(){
            public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> c,FileChooserParams p){
                if(cb!=null)cb.onReceiveValue(null);cb=c;
                try{startActivityForResult(p.createIntent(),10);}catch(Exception e){cb.onReceiveValue(null);cb=null;}return true;
            }
        });
        w.loadUrl("file:///android_asset/index.html");
    }
    void notifyUser(String msg){runOnUiThread(()->Toast.makeText(this,msg,Toast.LENGTH_LONG).show());}
    public class ReportBridge {
        @JavascriptInterface public void exportPng(String data,boolean share){
            if(Build.VERSION.SDK_INT<29){notifyUser("Для экспорта требуется Android 10 или новее");return;}
            new Thread(()->{
                Uri uri=null;
                try{
                    String prefix="data:image/png;base64,";
                    if(data==null||!data.startsWith(prefix))throw new Exception("Неверный формат PNG");
                    byte[] bytes=Base64.decode(data.substring(prefix.length()),Base64.DEFAULT);
                    ContentValues values=new ContentValues();
                    values.put(MediaStore.Images.Media.DISPLAY_NAME,"Fasad-"+System.currentTimeMillis()+".png");
                    values.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
                    values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/FasadMaster");
                    values.put(MediaStore.Images.Media.IS_PENDING,1);
                    uri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
                    if(uri==null)throw new Exception("Не удалось создать файл");
                    try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new Exception("Нет доступа к файлу");out.write(bytes);}
                    values.clear();values.put(MediaStore.Images.Media.IS_PENDING,0);getContentResolver().update(uri,values,null,null);
                    final Uri result=uri;
                    runOnUiThread(()->{
                        if(share){try{Intent send=new Intent(Intent.ACTION_SEND);send.setType("image/png");send.putExtra(Intent.EXTRA_STREAM,result);send.setClipData(ClipData.newRawUri("PNG",result));send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(send,"Поделиться накладной"));}catch(Exception e){notifyUser("PNG сохранён, но отправка недоступна");}}
                        else notifyUser("PNG сохранён в галерее: FasadMaster");
                    });
                }catch(Exception e){if(uri!=null)try{getContentResolver().delete(uri,null,null);}catch(Exception ignored){}notifyUser("Ошибка сохранения PNG: "+e.getMessage());}
            }).start();
        }
    }
    protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==10&&cb!=null){cb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(c,d));cb=null;}}
}
