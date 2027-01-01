package com.josue.gastos;
import android.app.*;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
  SQLiteDatabase db; LinearLayout contenido; TextView titulo;
  String pantalla="inicio";
  static final String[] CATS={"Comida","Transporte","Casa","Salud","Escuela","Trabajo","Ventas","Sueldo","Otro"};
  static final int AZUL=0xFF2E6BC4, VERDE=0xFF1E9E6A, ROJO=0xFFE05252, TEXTO=0xFF16324F, GRIS=0xFF5B7186;

  protected void onCreate(Bundle b){ super.onCreate(b);
    db=openOrCreateDatabase("gastos.db",MODE_PRIVATE,null);
    db.execSQL("CREATE TABLE IF NOT EXISTS movimientos(id INTEGER PRIMARY KEY AUTOINCREMENT,tipo INTEGER,monto INTEGER,categoria TEXT,nota TEXT,fecha TEXT)");
    LinearLayout raiz=new LinearLayout(this); raiz.setOrientation(LinearLayout.VERTICAL); raiz.setBackgroundColor(0xFFF4F8FF);
    LinearLayout cab=new LinearLayout(this); cab.setPadding(dp(20),dp(18),dp(20),dp(8)); cab.setGravity(Gravity.CENTER_VERTICAL);
    titulo=texto("💰 Gastos Diarios",24,TEXTO,true); cab.addView(titulo,new LinearLayout.LayoutParams(0,-2,1));
    Button exp=boton("CSV",AZUL); exp.setOnClickListener(v->exportar()); cab.addView(exp);
    raiz.addView(cab);
    ScrollView sc=new ScrollView(this); contenido=new LinearLayout(this); contenido.setOrientation(LinearLayout.VERTICAL); contenido.setPadding(dp(16),dp(8),dp(16),dp(16));
    sc.addView(contenido); raiz.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
    LinearLayout nav=new LinearLayout(this); nav.setBackgroundColor(Color.WHITE); nav.setPadding(dp(8),dp(8),dp(8),dp(12));
    nav.addView(navBtn("🏠\nInicio","inicio")); nav.addView(navBtn("🧾\nHistorial","historial"));
    Button mas=boton("＋ Registrar",VERDE); mas.setOnClickListener(v->formulario(null));
    nav.addView(mas,new LinearLayout.LayoutParams(0,dp(56),1.2f));
    nav.addView(navBtn("📊\nAnálisis","analisis"));
    raiz.addView(nav); setContentView(raiz); mostrar();
  }
  int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density); }
  TextView texto(String s,int sp,int color,boolean bold){ TextView t=new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(color); if(bold)t.setTypeface(Typeface.DEFAULT_BOLD); return t; }
  Button boton(String s,int color){ Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setAllCaps(false); b.setTextSize(15);
    GradientDrawable g=new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(16)); b.setBackground(g); return b; }
  Button navBtn(String s,String p){ Button b=new Button(this); b.setText(s); b.setAllCaps(false); b.setTextSize(13); b.setTextColor(TEXTO); b.setBackgroundColor(Color.TRANSPARENT);
    b.setOnClickListener(v->{pantalla=p; mostrar();}); b.setLayoutParams(new LinearLayout.LayoutParams(0,dp(56),1)); return b; }
  LinearLayout tarjeta(){ LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(dp(18),dp(16),dp(18),dp(16));
    GradientDrawable g=new GradientDrawable(); g.setColor(Color.WHITE); g.setCornerRadius(dp(20)); g.setStroke(dp(1),0xFFDCE9F7); l.setBackground(g);
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(12); l.setLayoutParams(p); return l; }

  List<Object[]> leer(String where,String[] args){
    List<Object[]> r=new ArrayList<>(); Cursor c=db.rawQuery("SELECT id,tipo,monto,categoria,nota,fecha FROM movimientos "+where+" ORDER BY fecha DESC,id DESC",args);
    while(c.moveToNext()) r.add(new Object[]{c.getLong(0),c.getInt(1),c.getLong(2),c.getString(3),c.getString(4),c.getString(5)});
    c.close(); return r;
  }
  long[] totales(List<Object[]> ms){ long ing=0,egr=0; for(Object[] m:ms){ if((int)m[1]==1)ing+=(long)m[2]; else egr+=(long)m[2]; } return new long[]{ing,egr,ing-egr}; }
  String hoy(){ return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date()); }

  void mostrar(){ contenido.removeAllViews();
    if(pantalla.equals("inicio")) inicio(); else if(pantalla.equals("historial")) historial(); else analisis();
  }
  void bloqueBalance(String etiqueta,List<Object[]> ms){
    long[] t=totales(ms); LinearLayout c=tarjeta();
    c.addView(texto(etiqueta,14,GRIS,true));
    c.addView(texto(Calculos.dinero(t[2]),34,t[2]>=0?VERDE:ROJO,true));
    c.addView(texto("⬆ Ingresos  "+Calculos.dinero(t[0])+"      ⬇ Egresos  "+Calculos.dinero(t[1]),15,TEXTO,false));
    contenido.addView(c);
  }
  void inicio(){
    bloqueBalance("BALANCE DE HOY",leer("WHERE fecha=?",new String[]{hoy()}));
    bloqueBalance("BALANCE DEL MES",leer("WHERE substr(fecha,1,7)=?",new String[]{hoy().substring(0,7)}));
    contenido.addView(texto("Movimientos de hoy",18,TEXTO,true));
    List<Object[]> ms=leer("WHERE fecha=?",new String[]{hoy()});
    if(ms.isEmpty()) contenido.addView(texto("Sin movimientos hoy. Toca ＋ Registrar.",15,GRIS,false));
    for(Object[] m:ms) fila(m);
  }
  void historial(){
    contenido.addView(texto("Historial (toca para editar)",18,TEXTO,true));
    List<Object[]> ms=leer("",null);
    if(ms.isEmpty()) contenido.addView(texto("Aún no hay movimientos.",15,GRIS,false));
    for(Object[] m:ms) fila(m);
  }
  String icono(String cat){ switch(cat){case "Comida":return "🍔";case "Transporte":return "🚗";case "Casa":return "🏠";case "Salud":return "💊";case "Escuela":return "🎓";case "Trabajo":return "💼";case "Ventas":return "🛒";case "Sueldo":return "💵";default:return "📌";} }
  void fila(Object[] m){
    LinearLayout c=tarjeta(); LinearLayout h=new LinearLayout(this); h.setGravity(Gravity.CENTER_VERTICAL);
    TextView ic=texto(icono((String)m[3]),26,TEXTO,false); ic.setPadding(0,0,dp(12),0); h.addView(ic);
    LinearLayout col=new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
    col.addView(texto((String)m[3]+(((String)m[4]).isEmpty()?"":" · "+m[4]),16,TEXTO,true));
    col.addView(texto((String)m[5],13,GRIS,false)); h.addView(col,new LinearLayout.LayoutParams(0,-2,1));
    boolean ing=(int)m[1]==1;
    h.addView(texto((ing?"+":"−")+Calculos.dinero((long)m[2]),17,ing?VERDE:ROJO,true));
    c.addView(h); c.setOnClickListener(v->formulario(m)); contenido.addView(c);
  }
  void analisis(){
    Calendar cal=Calendar.getInstance(); cal.add(Calendar.DAY_OF_YEAR,-6);
    String desde=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(cal.getTime());
    bloqueBalance("ÚLTIMOS 7 DÍAS",leer("WHERE fecha>=?",new String[]{desde}));
    bloqueBalance("ESTE MES",leer("WHERE substr(fecha,1,7)=?",new String[]{hoy().substring(0,7)}));
    contenido.addView(texto("Egresos del mes por categoría",18,TEXTO,true));
    Map<String,Long> por=new TreeMap<>(); long max=1;
    for(Object[] m:leer("WHERE tipo=0 AND substr(fecha,1,7)=?",new String[]{hoy().substring(0,7)})){
      long v=por.getOrDefault((String)m[3],0L)+(long)m[2]; por.put((String)m[3],v); max=Math.max(max,v);
    }
    if(por.isEmpty()) contenido.addView(texto("Sin egresos este mes.",15,GRIS,false));
    for(Map.Entry<String,Long> e:por.entrySet()){
      LinearLayout c=tarjeta();
      c.addView(texto(icono(e.getKey())+" "+e.getKey()+"   "+Calculos.dinero(e.getValue()),16,TEXTO,true));
      View barra=new View(this); GradientDrawable g=new GradientDrawable(); g.setColor(ROJO); g.setCornerRadius(dp(6)); barra.setBackground(g);
      int ancho=(int)((getResources().getDisplayMetrics().widthPixels-dp(80))*(e.getValue()/(double)max));
      barra.setLayoutParams(new LinearLayout.LayoutParams(Math.max(dp(12),ancho),dp(14))); c.addView(barra); contenido.addView(c);
    }
  }
  void formulario(Object[] m){
    LinearLayout f=new LinearLayout(this); f.setOrientation(LinearLayout.VERTICAL); f.setPadding(dp(20),dp(10),dp(20),dp(4));
    Spinner tipo=new Spinner(this); tipo.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"⬇ Egreso","⬆ Ingreso"}));
    EditText monto=new EditText(this); monto.setHint("Monto, ej. 150.50"); monto.setInputType(8194);
    Spinner cat=new Spinner(this); cat.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,CATS));
    EditText nota=new EditText(this); nota.setHint("Nota (opcional)");
    EditText fecha=new EditText(this); fecha.setText(hoy()); fecha.setHint("Fecha AAAA-MM-DD");
    if(m!=null){ tipo.setSelection((int)m[1]); monto.setText(String.format(Locale.US,"%.2f",(long)m[2]/100.0));
      cat.setSelection(Arrays.asList(CATS).indexOf(m[3])); nota.setText((String)m[4]); fecha.setText((String)m[5]); }
    f.addView(tipo); f.addView(monto); f.addView(cat); f.addView(nota); f.addView(fecha);
    AlertDialog.Builder d=new AlertDialog.Builder(this).setTitle(m==null?"Registrar movimiento":"Editar movimiento").setView(f)
      .setPositiveButton("Guardar",(x,w)->{
        try{ long cent=Calculos.parsearMonto(monto.getText().toString());
          ContentValues v=new ContentValues(); v.put("tipo",tipo.getSelectedItemPosition()); v.put("monto",cent);
          v.put("categoria",(String)cat.getSelectedItem()); v.put("nota",nota.getText().toString().trim()); v.put("fecha",fecha.getText().toString().trim());
          if(m==null) db.insert("movimientos",null,v); else db.update("movimientos",v,"id=?",new String[]{""+m[0]});
          mostrar(); Toast.makeText(this,"Guardado ✅",Toast.LENGTH_SHORT).show();
        }catch(Exception e){ Toast.makeText(this,"Revisa el monto",Toast.LENGTH_LONG).show(); }
      }).setNegativeButton("Cancelar",null);
    if(m!=null) d.setNeutralButton("Borrar",(x,w)->{ db.delete("movimientos","id=?",new String[]{""+m[0]}); mostrar(); });
    d.show();
  }
  void exportar(){
    StringBuilder sb=new StringBuilder("fecha,tipo,categoria,nota,monto\n");
    for(Object[] m:leer("",null)) sb.append(m[5]).append(',').append((int)m[1]==1?"ingreso":"egreso").append(',')
      .append(Calculos.csvEscape((String)m[3])).append(',').append(Calculos.csvEscape((String)m[4])).append(',')
      .append(String.format(Locale.US,"%.2f",(long)m[2]/100.0)).append('\n');
    Intent i=new Intent(Intent.ACTION_SEND); i.setType("text/csv"); i.putExtra(Intent.EXTRA_SUBJECT,"gastos-diarios.csv"); i.putExtra(Intent.EXTRA_TEXT,sb.toString());
    startActivity(Intent.createChooser(i,"Exportar CSV"));
  }
}
