package com.example.swiftpos;
import android.app.*;
import android.os.Bundle;
import android.content.Intent;
import android.webkit.*;
import android.view.*;
public class CounterActivity extends Activity {
    WebView web;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        web=new WebView(this);
        setContentView(web);
        ((View)web.getParent()).setOnApplyWindowInsetsListener((v,w)->{
            v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());
            return w;
        });
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setBlockNetworkLoads(true);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){return true;}
        });
        try(java.io.InputStream in=getAssets().open("SwiftPOS.html")){
            java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
            byte[] buf=new byte[8192];int n;
            while((n=in.read(buf))!=-1)out.write(buf,0,n);
            web.loadDataWithBaseURL("https://swiftpos.invalid/",out.toString("UTF-8"),"text/html","UTF-8",null);
        }catch(Exception ex){classic();}
    }
    private void classic(){startActivity(new Intent(this,MainActivity.class));}
    @Override public void onBackPressed(){
        web.evaluateJavascript("(function(){if(modal.open){modal.close();return true}if($('cart').className){$('cart').className='';return true}if(page){go(0);return true}return false})()",r->{
            if(!"true".equals(r))new AlertDialog.Builder(this).setTitle("SwiftPOS Preview").setNegativeButton("Stay",null).setNeutralButton("Classic screens",(d,i)->classic()).setPositiveButton("Exit",(d,i)->finish()).show();
        });
    }
}
