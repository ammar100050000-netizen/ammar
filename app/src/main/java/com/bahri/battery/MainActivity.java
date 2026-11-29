package com.bahri.battery;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.os.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import rikka.shizuku.Shizuku;
public final class MainActivity extends Activity {
 private static final int REQUEST=37;
 private final Handler ui=new Handler(Looper.getMainLooper());
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final Map<String,CheckBox> apps=new LinkedHashMap<>();
 private TextView status; private Button connect,stop; private volatile IControl control;
 private boolean binding,requested,destroyed,bound; private Shizuku.UserServiceArgs args;
 private final Runnable timeout=()->{if(binding){binding=false;control=null;unbind();show("انتهت مهلة الاتصال. جرّب مرة ثانية.");}};
 private final Shizuku.OnBinderReceivedListener received=()->ui.post(()->{if(!destroyed){if(requested)activate();else refresh();}});
 private final Shizuku.OnBinderDeadListener dead=()->ui.post(()->{if(!destroyed){control=null;binding=false;bound=false;requested=false;ui.removeCallbacks(timeout);show("انقطع Shizuku. شغّله وأعد التفعيل.");}});
 private final Shizuku.OnRequestPermissionResultListener permission=(code,result)->ui.post(()->{if(destroyed||code!=REQUEST)return;requested=false;if(result==PackageManager.PERMISSION_GRANTED)activate();else show("تم رفض صلاحية Shizuku.");});
 private final ServiceConnection connection=new ServiceConnection(){
 @Override public void onServiceConnected(ComponentName n,IBinder b){ui.post(()->{if(destroyed||!binding)return;IControl candidate=IControl.Stub.asInterface(b);worker.execute(()->{try{int id=candidate.uid();if(id!=2000&&id!=0)throw new SecurityException("Unexpected UID "+id);ui.post(()->{if(destroyed||!binding)return;ui.removeCallbacks(timeout);binding=false;control=candidate;show("التحكم فعّال • UID "+id);});}catch(Exception e){ui.post(()->{if(!destroyed){binding=false;control=null;show("فشل التحقق: "+e.getMessage());}});}});});}
 @Override public void onServiceDisconnected(ComponentName n){ui.post(()->{if(!destroyed){control=null;binding=false;show("انقطع التحكم. أعد التفعيل.");}});}
 };
 @Override public void onCreate(Bundle b){super.onCreate(b);args=new Shizuku.UserServiceArgs(new ComponentName(this,ControlService.class)).processNameSuffix("control").daemon(false).version(3);
 ScrollView scroll=new ScrollView(this);LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(24,36,24,24);panel.setBackgroundColor(Color.rgb(8,33,45));scroll.addView(panel);setContentView(scroll);
 TextView title=new TextView(this);title.setText("بحري | التحكم بالبطارية");title.setTextColor(0xff8df5df);title.setTextSize(25);panel.addView(title);
 status=new TextView(this);status.setTextSize(16);status.setPadding(0,20,0,20);panel.addView(status);
 connect=new Button(this);connect.setText("تفعيل التحكم");connect.setOnClickListener(v->activate());panel.addView(connect);
 stop=new Button(this);stop.setText("إيقاف التطبيقات المختارة");stop.setEnabled(false);stop.setOnClickListener(v->confirmStop());panel.addView(stop);
 TextView hint=new TextView(this);hint.setText("اختر التطبيقات غير الضرورية فقط. قد تتوقف إشعاراتها حتى فتحها مجدداً. لا تغيير للهرتز أو وضع الطاقة.");panel.addView(hint);
 loadApps(panel);Shizuku.addRequestPermissionResultListener(permission);Shizuku.addBinderDeadListener(dead);Shizuku.addBinderReceivedListenerSticky(received);refresh();}
 private void loadApps(LinearLayout panel){PackageManager pm=getPackageManager();List<ResolveInfo> list=pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);list.sort(Comparator.comparing(r->r.loadLabel(pm).toString()));String home="";ResolveInfo h=pm.resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),PackageManager.MATCH_DEFAULT_ONLY);if(h!=null)home=h.activityInfo.packageName;
 for(ResolveInfo r:list){ApplicationInfo info=r.activityInfo.applicationInfo;String pkg=info.packageName;if((info.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0||pkg.equals(home)||apps.containsKey(pkg))continue;try{CommandPolicy.stop(pkg,android.os.Process.myUid()/100000);}catch(IllegalArgumentException ex){continue;}CheckBox cb=new CheckBox(this);cb.setText(r.loadLabel(pm));apps.put(pkg,cb);panel.addView(cb);}}
 private void show(String text){status.setText(text);connect.setEnabled(!binding&&!requested);stop.setEnabled(control!=null&&!binding);}
 private void refresh(){if(control!=null){show("التحكم فعّال");return;}try{show(!Shizuku.pingBinder()?"Shizuku غير متصل":Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED?"الصلاحية جاهزة، اضغط تفعيل التحكم":"اضغط تفعيل التحكم لمنح الصلاحية");}catch(Exception e){show("تعذّر فحص Shizuku: "+e.getMessage());}}
 private void unbind(){if(bound){try{Shizuku.unbindUserService(args,connection,true);}catch(Exception ignored){}bound=false;}}
 private void activate(){if(destroyed||binding||control!=null)return;try{if(!Shizuku.pingBinder()){requested=false;show("شغّل Shizuku أولاً ثم أعد المحاولة");return;}if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){requested=true;show("بانتظار الموافقة على الصلاحية");Shizuku.requestPermission(REQUEST);return;}requested=false;unbind();binding=true;show("جاري ربط خدمة التحكم...");ui.postDelayed(timeout,12000);Shizuku.bindUserService(args,connection);bound=true;}catch(Exception e){requested=false;binding=false;ui.removeCallbacks(timeout);show("فشل التفعيل: "+e.getMessage());}}
 private void confirmStop(){List<String> chosen=new ArrayList<>();for(Map.Entry<String,CheckBox> e:apps.entrySet())if(e.getValue().isChecked())chosen.add(e.getKey());if(chosen.isEmpty()){show("اختار تطبيق واحد على الأقل");return;}new AlertDialog.Builder(this).setTitle("إيقاف "+chosen.size()+" تطبيق").setMessage("قد تتوقف الإشعارات. تقدر تفتح التطبيقات من جديد بأي وقت.").setNegativeButton("إلغاء",null).setPositiveButton("إيقاف",(d,w)->stopApps(chosen)).show();}
 private void stopApps(List<String> chosen){IControl service=control;if(service==null)return;stop.setEnabled(false);status.setText("جاري الإيقاف...");int user=android.os.Process.myUid()/100000;worker.execute(()->{int ok=0;List<String> errors=new ArrayList<>();for(String p:chosen){try{String result=service.stopApp(p,user);if("OK".equals(result))ok++;else errors.add(p+": "+result);}catch(Exception e){errors.add(p+": "+e.getMessage());}}final String result="تم إيقاف "+ok+" من "+chosen.size()+(errors.isEmpty()?"":"\n"+android.text.TextUtils.join("\n",errors));ui.post(()->{if(!destroyed)show(result);});});}
 @Override protected void onResume(){super.onResume();if(status!=null&&!binding&&!requested)refresh();}
 @Override protected void onDestroy(){destroyed=true;ui.removeCallbacksAndMessages(null);Shizuku.removeBinderReceivedListener(received);Shizuku.removeBinderDeadListener(dead);Shizuku.removeRequestPermissionResultListener(permission);unbind();worker.shutdownNow();super.onDestroy();}
}