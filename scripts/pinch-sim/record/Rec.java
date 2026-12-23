import android.content.Context; import android.hardware.*; import android.os.*; import java.io.*; import java.util.*;
public class Rec {
  public static void main(String[] a) throws Exception {
    Looper.prepareMainLooper();
    Class<?> at=Class.forName("android.app.ActivityThread"); Object t=at.getMethod("systemMain").invoke(null);
    Context c=((Context)at.getMethod("getSystemContext").invoke(t)).createPackageContext("com.android.shell",0);
    final PrintWriter w=new PrintWriter(new BufferedWriter(new FileWriter(a[0]),1<<16));
    long secs=Long.parseLong(a[1]);
    w.println("S "+System.currentTimeMillis()+" "+SystemClock.elapsedRealtimeNanos());
    SensorManager m=(SensorManager)c.getSystemService(Context.SENSOR_SERVICE); int n=0;
    for(final Sensor s:m.getSensorList(Sensor.TYPE_ALL)){
      final String k; boolean wake=s.isWakeUpSensor();
      if(s.getVendor().equals("STMicro")&&s.getType()==1&&wake)k="A"; else if(s.getVendor().equals("STMicro")&&s.getType()==4&&wake)k="G";
      else if(s.getType()==33171134)k=wake?"PW":"PN"; else if(s.getType()==26&&wake)k="TILT"; else if(s.getType()==33171122&&wake)k="TICM"; else continue;
      boolean ok=m.registerListener(new SensorEventListener(){ public void onAccuracyChanged(Sensor q,int i){}
        public void onSensorChanged(SensorEvent e){ StringBuilder b=new StringBuilder(k).append(' ').append(SystemClock.elapsedRealtimeNanos()).append(' ').append(e.timestamp);
          for(int i=0;i<Math.min(3,e.values.length);i++)b.append(' ').append(e.values[i]); w.println(b); if(!k.equals("A")&&!k.equals("G"))w.flush(); }},s,(k.equals("A")||k.equals("G"))?5000:0);
      System.out.println(k+" "+s.getName()+" "+ok); if(ok)n++; }
    final Handler h=new Handler(Looper.getMainLooper());
    h.postDelayed(()->{w.flush();w.close();System.out.println("done");System.exit(0);},secs*1000);
    Looper.loop(); } }
