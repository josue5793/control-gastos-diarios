package com.josue.gastos;
import android.app.*;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.net.Uri;
import android.provider.Settings;
import android.content.pm.*;
import android.hardware.biometrics.*;
import android.security.keystore.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
  SQLiteDatabase db; LinearLayout contenido; TextView titulo;
  String pantalla="inicio";
  SharedPreferences prefs; boolean desbloqueado=false, autenticando=false, omitirBloqueo=false, interfazCreada=false;
  // Generado por compilar.sh desde version.properties (única fuente).
  static final String VERSION=Version.VERSION; static final int VERSION_CODE=Version.VERSION_CODE;
  static final String URL_RELEASES="https://api.github.com/repos/josue5793/control-gastos-diarios/releases/latest";
  // Categorías separadas por tipo (v1.8): ver Calculos.CATEGORIAS_*.
  static final String NOVEDADES=
    "• Nueva visualización de la base de datos SQLite dentro de la app: Configuración → Datos → Ver diagrama EER de la BD.\n"+
    "• Muestra entidades, relaciones 1:N y campos de gastos.db en modo solo lectura, sin mostrar montos ni notas.\n"+
    "• Aclara qué es tabla física (movimientos) y qué es catálogo conceptual en código (tipo y categoría).";
  static final int VERDE=0xFF047857, ROJO=0xFFB91C1C;
  // Colores del tema elegido (v1.9): se cargan de Temas según ajustes.
  Temas.Paleta paleta; int AZUL,TEXTO,GRIS,ACENTO,FONDO,SUPERFICIE,BORDE;
  List<Button> navBotones=new ArrayList<>();
  void cargarTema(){
    paleta=Temas.porClave(prefs.getString("tema",null));
    AZUL=paleta.primario; ACENTO=paleta.acento; FONDO=paleta.fondo;
    SUPERFICIE=paleta.superficie; TEXTO=paleta.texto; GRIS=paleta.gris; BORDE=paleta.borde;
  }

  protected void onCreate(Bundle b){ super.onCreate(b);
    prefs=getSharedPreferences("ajustes",MODE_PRIVATE); cargarTema();
    instalarCapturaErrores(); aplicarCapturas();
    db=openOrCreateDatabase("gastos.db",MODE_PRIVATE,null);
    db.execSQL("CREATE TABLE IF NOT EXISTS movimientos(id INTEGER PRIMARY KEY AUTOINCREMENT,tipo INTEGER,monto INTEGER,categoria TEXT,nota TEXT,fecha TEXT)");
    migrarCategorias();
    manejarResultadoInstalacion(getIntent());
    if(bloqueoActivo()){ mostrarBloqueo(); }
    else { desbloqueado=true; crearInterfaz(); buscarActualizacion(false); }
  }
  protected void onNewIntent(Intent i){ super.onNewIntent(i); setIntent(i); manejarResultadoInstalacion(i); }
  protected void onStop(){ super.onStop();
    if(bloqueoActivo()&&desbloqueado&&!autenticando&&!omitirBloqueo) desbloqueado=false;
    omitirBloqueo=false;
  }
  protected void onResume(){ super.onResume();
    if(bloqueoActivo()&&!desbloqueado&&!autenticando) mostrarBloqueo();
  }
  boolean bloqueoActivo(){ return prefs.getBoolean("bloqueo",false); }
  /** Capturas permitidas por defecto; solo se bloquean si Josué lo activa en Ajustes. */
  boolean capturasBloqueadas(){ return prefs.getBoolean("bloquear_capturas",false); }
  void aplicarCapturas(){
    if(capturasBloqueadas()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
  }

  /** Ojo del saldo principal (v1.7): persistente en ajustes. */
  boolean saldoVisible(){ return prefs.getBoolean("saldo_visible",true); }
  boolean ocultarDetalleSaldo(){ return prefs.getBoolean("ocultar_detalle_saldo",true); }
  String dineroPrincipal(long centavos){ return Calculos.dineroVisible(centavos,saldoVisible()); }
  String dineroDetalle(long centavos){
    return Calculos.dineroVisible(centavos,saldoVisible()||!ocultarDetalleSaldo());
  }

  // ---------- LOGS de errores (locales, copiar/enviar) ----------
  File archivoLogs(){ return new File(getFilesDir(),"logs.txt"); }
  void instalarCapturaErrores(){
    Thread.UncaughtExceptionHandler previo=Thread.getDefaultUncaughtExceptionHandler();
    Thread.setDefaultUncaughtExceptionHandler((hilo,error)->{
      registrarError("error no capturado en hilo "+hilo.getName(),error);
      if(previo!=null) previo.uncaughtException(hilo,error);
    });
  }
  synchronized void registrarError(String contexto,Throwable error){
    try{
      StringBuilder sb=new StringBuilder();
      sb.append('[').append(new SimpleDateFormat("dd/MM/yy HH:mm:ss",Locale.US).format(new Date()))
        .append("] v").append(VERSION).append(" ERROR ").append(contexto);
      if(error!=null){
        sb.append(": ").append(error);
        StringWriter sw=new StringWriter(); error.printStackTrace(new PrintWriter(sw));
        sb.append('\n').append(sw.toString().trim());
      }
      sb.append("\n---\n");
      File f=archivoLogs();
      try(FileOutputStream out=new FileOutputStream(f,true)){
        out.write(sb.toString().getBytes(StandardCharsets.UTF_8));
      }
      if(f.length()>100*1024){ // tope ~100 KB: se conserva la mitad reciente
        String todo=leerLogs();
        String recorte=todo.substring(todo.length()/2);
        int corte=recorte.indexOf("---\n");
        if(corte>=0) recorte=recorte.substring(corte+4);
        try(FileOutputStream out=new FileOutputStream(f,false)){
          out.write(recorte.getBytes(StandardCharsets.UTF_8));
        }
      }
    }catch(Exception ignorado){ /* el log nunca debe tumbar la app */ }
  }
  String leerLogs(){
    try{
      File f=archivoLogs(); if(!f.exists()) return "";
      try(FileInputStream in=new FileInputStream(f)){ return leerTodo(in); }
    }catch(Exception e){ return ""; }
  }
  void verLogs(){
    String logs=leerLogs();
    TextView t=texto(logs.isEmpty()?"Sin errores registrados. ✅":logs,12,TEXTO,false);
    t.setTypeface(Typeface.MONOSPACE); t.setTextIsSelectable(true); t.setPadding(dp(16),dp(12),dp(16),dp(12));
    ScrollView sc=new ScrollView(this); sc.addView(t);
    new AlertDialog.Builder(this).setTitle("🧾 LOGS de errores").setView(sc)
      .setPositiveButton("Copiar",(x,w)->copiarLogs())
      .setNeutralButton("Enviar",(x,w)->enviarLogs())
      .setNegativeButton("Cerrar",null).show();
  }
  void copiarLogs(){
    String logs=leerLogs();
    ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
    cm.setPrimaryClip(ClipData.newPlainText("LOGS Gastos Diarios v"+VERSION,
      logs.isEmpty()?"Sin errores registrados.":logs));
    Toast.makeText(this,"LOGS copiados 📋",Toast.LENGTH_SHORT).show();
  }
  void enviarLogs(){
    String logs=leerLogs();
    Intent i=new Intent(Intent.ACTION_SEND); i.setType("text/plain");
    i.putExtra(Intent.EXTRA_SUBJECT,"LOGS Gastos Diarios v"+VERSION);
    i.putExtra(Intent.EXTRA_TEXT,logs.isEmpty()?"Sin errores registrados.":logs);
    omitirBloqueo=true; startActivity(Intent.createChooser(i,"Enviar LOGS"));
  }
  void crearInterfaz(){ if(interfazCreada){ mostrar(); return; } interfazCreada=true;
    LinearLayout raiz=new LinearLayout(this); raiz.setOrientation(LinearLayout.VERTICAL); raiz.setBackgroundColor(FONDO);
    LinearLayout cab=new LinearLayout(this); cab.setPadding(dp(20),dp(18),dp(20),dp(8)); cab.setGravity(Gravity.CENTER_VERTICAL);
    LinearLayout cabCol=new LinearLayout(this); cabCol.setOrientation(LinearLayout.VERTICAL);
    titulo=texto("💰 Gastos Diarios",25,TEXTO,true); cabCol.addView(titulo);
    cabCol.addView(texto("Tu dinero, claro cada día · "+paleta.nombre,13,GRIS,false));
    cab.addView(cabCol,new LinearLayout.LayoutParams(0,-2,1));
    Button exp=boton("CSV",AZUL); exp.setOnClickListener(v->exportar()); cab.addView(exp);
    raiz.addView(cab);
    ScrollView sc=new ScrollView(this); contenido=new LinearLayout(this); contenido.setOrientation(LinearLayout.VERTICAL); contenido.setPadding(dp(16),dp(8),dp(16),dp(16));
    sc.addView(contenido); raiz.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
    LinearLayout nav=new LinearLayout(this); nav.setBackgroundColor(SUPERFICIE); navBotones.clear(); nav.setPadding(dp(8),dp(8),dp(8),dp(12));
    nav.addView(navBtn("🏠\nInicio","inicio")); nav.addView(navBtn("🧾\nHistorial","historial"));
    Button mas=boton("＋ Registrar",ACENTO); mas.setOnClickListener(v->formulario(null));
    nav.addView(mas,new LinearLayout.LayoutParams(0,dp(56),1.2f));
    nav.addView(navBtn("📊\nAnálisis","analisis")); nav.addView(navBtn("⚙️\nAjustes","ajustes"));
    raiz.addView(nav); setContentView(raiz); mostrar();
  }
  int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density); }
  TextView texto(String s,int sp,int color,boolean bold){ TextView t=new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(color); if(bold)t.setTypeface(Typeface.DEFAULT_BOLD); return t; }
  Button boton(String s,int color){ Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setAllCaps(false); b.setTextSize(15);
    GradientDrawable g=new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(16)); b.setBackground(g); return b; }
  Button navBtn(String s,String p){ Button b=new Button(this); b.setText(s); b.setAllCaps(false); b.setTextSize(12);
    b.setTag(p); b.setMinWidth(0); b.setMinimumWidth(0); b.setPadding(dp(2),dp(4),dp(2),dp(4));
    b.setOnClickListener(v->{pantalla=p; mostrar();}); b.setLayoutParams(new LinearLayout.LayoutParams(0,dp(56),1));
    navBotones.add(b); return b; }
  void pintarNav(){
    for(Button b:navBotones){
      boolean sel=pantalla.equals(b.getTag());
      GradientDrawable g=new GradientDrawable(); g.setCornerRadius(dp(16));
      g.setColor(sel?AZUL:Color.TRANSPARENT); b.setBackground(g);
      b.setTextColor(sel?Color.WHITE:TEXTO);
      b.setTypeface(sel?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
    }
  }
  LinearLayout tarjeta(){ LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(dp(18),dp(16),dp(18),dp(16));
    GradientDrawable g=new GradientDrawable(); g.setColor(SUPERFICIE); g.setCornerRadius(dp(20)); g.setStroke(dp(1),BORDE); l.setBackground(g);
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(12); l.setLayoutParams(p); return l; }

  List<Object[]> leer(String where,String[] args){
    List<Object[]> r=new ArrayList<>(); Cursor c=db.rawQuery("SELECT id,tipo,monto,categoria,nota,fecha FROM movimientos "+where+" ORDER BY fecha DESC,id DESC",args);
    while(c.moveToNext()) r.add(new Object[]{c.getLong(0),c.getInt(1),c.getLong(2),c.getString(3),c.getString(4),c.getString(5)});
    c.close(); return r;
  }
  long[] totales(List<Object[]> ms){ long ing=0,egr=0; for(Object[] m:ms){ if((int)m[1]==1)ing+=(long)m[2]; else egr+=(long)m[2]; } return new long[]{ing,egr,ing-egr}; }
  /** Migración v1.8 (idempotente): deja cada movimiento en una categoría
      válida para su tipo; si cambia, la original queda anotada en la nota. */
  void migrarCategorias(){
    try{
      Cursor c=db.rawQuery("SELECT id,tipo,categoria,nota FROM movimientos",null);
      List<Object[]> cambios=new ArrayList<>();
      while(c.moveToNext()){
        long id=c.getLong(0); int tipo=c.getInt(1);
        String cat=c.getString(2), nota=c.getString(3);
        String nueva=Calculos.categoriaMigrada(tipo,cat);
        if(!nueva.equals(cat))
          cambios.add(new Object[]{id,nueva,Calculos.notaTrasMigracion(nota,cat,nueva)});
      }
      c.close();
      if(cambios.isEmpty()) return;
      db.beginTransaction();
      try{
        for(Object[] x:cambios){
          ContentValues v=new ContentValues();
          v.put("categoria",(String)x[1]); v.put("nota",(String)x[2]);
          db.update("movimientos",v,"id=?",new String[]{""+x[0]});
        }
        db.setTransactionSuccessful();
      } finally { db.endTransaction(); }
    }catch(Exception e){ registrarError("migrar categorías v1.8",e); }
  }
  String hoy(){ return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date()); }
  /** Fecha ISO estricta AAAA-MM-DD y real (2027-02-30 no pasa). */
  boolean fechaIsoValida(String f){ return Calculos.fechaIsoValida(f); }
  /** Selector de fecha: arranca en la fecha actual del campo (hoy o la del movimiento al editar). */
  void elegirFecha(EditText campo){
    Calendar cal=Calendar.getInstance();
    String actual=campo.getTag() instanceof String?(String)campo.getTag():"";
    if(fechaIsoValida(actual)){
      cal.set(Integer.parseInt(actual.substring(0,4)),
              Integer.parseInt(actual.substring(5,7))-1,
              Integer.parseInt(actual.substring(8,10)));
    }
    new DatePickerDialog(this,(vista,anio,mes,dia)->{
        String iso=String.format(Locale.US,"%04d-%02d-%02d",anio,mes+1,dia);
        campo.setTag(iso); campo.setText(Calculos.fechaVisible(iso));
      },
      cal.get(Calendar.YEAR),cal.get(Calendar.MONTH),cal.get(Calendar.DAY_OF_MONTH)).show();
  }

  void mostrar(){ pintarNav(); contenido.removeAllViews();
    if(pantalla.equals("inicio")) inicio(); else if(pantalla.equals("historial")) historial();
    else if(pantalla.equals("ajustes")) ajustes(); else if(pantalla.equals("base_datos")) baseDatos();
    else analisis();
  }
  void bloqueBalance(String etiqueta,List<Object[]> ms){
    long[] t=totales(ms); LinearLayout c=tarjeta();
    c.addView(texto(etiqueta,14,AZUL,true));
    c.addView(texto(Calculos.dinero(t[2]),34,t[2]>=0?VERDE:ROJO,true));
    c.addView(texto("⬆ Ingresos  "+Calculos.dinero(t[0])+"      ⬇ Egresos  "+Calculos.dinero(t[1]),15,TEXTO,false));
    contenido.addView(c);
  }
  void inicio(){
    long[] th=totales(leer("WHERE fecha=?",new String[]{hoy()}));
    long[] tm=totales(leer("WHERE substr(fecha,1,7)=?",new String[]{hoy().substring(0,7)}));
    // Carátula v1.9: degradado vivo primario -> acento, texto blanco AA.
    LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dp(22),dp(20),dp(22),dp(20));
    GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{AZUL,ACENTO});
    g.setCornerRadius(dp(28)); card.setBackground(g); card.setElevation(dp(4));
    LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2); cp.bottomMargin=dp(14); card.setLayoutParams(cp);
    LinearLayout filaMarca=new LinearLayout(this); filaMarca.setGravity(Gravity.CENTER_VERTICAL);
    filaMarca.addView(texto("💳  GASTOS DIARIOS",14,Color.WHITE,true),new LinearLayout.LayoutParams(0,-2,1));
    TextView chipVersion=texto("v"+VERSION,12,Color.WHITE,true); chipVersion.setGravity(Gravity.CENTER);
    GradientDrawable gv=new GradientDrawable(); gv.setColor(0x33FFFFFF); gv.setCornerRadius(dp(12));
    gv.setStroke(dp(1),0x66FFFFFF); chipVersion.setBackground(gv); chipVersion.setPadding(dp(10),dp(3),dp(10),dp(3));
    filaMarca.addView(chipVersion);
    card.addView(filaMarca);
    LinearLayout filaSaldo=new LinearLayout(this); filaSaldo.setGravity(Gravity.CENTER_VERTICAL);
    filaSaldo.addView(texto("Balance del mes",14,Color.WHITE,false),new LinearLayout.LayoutParams(0,-2,1));
    Button ojo=new Button(this);
    ojo.setText(saldoVisible()?"👁️":"🙈"); ojo.setTextSize(20); ojo.setAllCaps(false);
    ojo.setBackgroundColor(Color.TRANSPARENT); ojo.setMinWidth(0); ojo.setMinimumWidth(0);
    ojo.setPadding(dp(10),dp(2),dp(2),dp(2));
    ojo.setContentDescription(saldoVisible()?"Ocultar saldo":"Mostrar saldo");
    ojo.setOnClickListener(v->{
      boolean nuevo=!saldoVisible();
      prefs.edit().putBoolean("saldo_visible",nuevo).apply();
      Toast.makeText(this,nuevo?"Saldo visible 👁️":"Saldo oculto 🙈",Toast.LENGTH_SHORT).show();
      mostrar();
    });
    filaSaldo.addView(ojo,new LinearLayout.LayoutParams(dp(56),dp(44)));
    card.addView(filaSaldo);
    card.addView(texto(dineroPrincipal(tm[2]),42,Color.WHITE,true));
    LinearLayout detalle=new LinearLayout(this);
    String[][] datosDetalle={{"⬆ Ingresos",dineroDetalle(tm[0])},{"⬇ Egresos",dineroDetalle(tm[1])},{"Hoy",dineroDetalle(th[2])}};
    for(int i=0;i<datosDetalle.length;i++){
      LinearLayout mini=new LinearLayout(this); mini.setOrientation(LinearLayout.VERTICAL);
      mini.setPadding(dp(10),dp(8),dp(10),dp(8));
      GradientDrawable gm=new GradientDrawable(); gm.setColor(0x2EFFFFFF); gm.setCornerRadius(dp(16));
      gm.setStroke(dp(1),0x4DFFFFFF); mini.setBackground(gm);
      mini.addView(texto(datosDetalle[i][0],12,Color.WHITE,false));
      TextView valor=texto(datosDetalle[i][1],15,Color.WHITE,true);
      valor.setAutoSizeTextTypeUniformWithConfiguration(11,15,1,android.util.TypedValue.COMPLEX_UNIT_SP);
      mini.addView(valor);
      LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(0,-2,1);
      if(i<datosDetalle.length-1) mp.rightMargin=dp(8);
      detalle.addView(mini,mp);
    }
    LinearLayout.LayoutParams dpDetalle=new LinearLayout.LayoutParams(-1,-2); dpDetalle.topMargin=dp(12);
    card.addView(detalle,dpDetalle);
    contenido.addView(card);
    LinearLayout rapido=new LinearLayout(this);
    Button bEgr=boton("⬇  Egreso",ROJO); bEgr.setTextSize(18); bEgr.setOnClickListener(v->formulario(null,0));
    Button bIng=boton("⬆  Ingreso",VERDE); bIng.setTextSize(18); bIng.setOnClickListener(v->formulario(null,1));
    LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(60),1); bp.rightMargin=dp(8);
    rapido.addView(bEgr,bp); rapido.addView(bIng,new LinearLayout.LayoutParams(0,dp(60),1));
    LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2); rp.bottomMargin=dp(14); rapido.setLayoutParams(rp);
    contenido.addView(rapido);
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
  String icono(String cat){ if(cat==null) return "📌"; switch(cat){case "Comida":return "🍔";case "Transporte":return "🚗";case "Casa":return "🏠";case "Salud":return "💊";case "Escuela":return "🎓";case "Trabajo":return "💼";case "Ventas":return "🛒";case "Sueldo":return "💵";case "Honorarios":return "🧾";case "Beca":return "🏅";case "Reembolso":return "↩️";case "Intereses":return "🏦";case "Renta":return "🔑";case "Capital inicial":return "🌱";case "Otro ingreso":return "💰";default:return "📌";} }
  int colorCat(String cat){ if(cat==null) return 0xFFF2C94C; switch(cat){case "Comida":return 0xFFF2994A;case "Transporte":return 0xFF2E6BC4;case "Casa":return 0xFF9B51E0;case "Salud":return 0xFFE05252;case "Escuela":return 0xFF00A8A8;case "Trabajo":return 0xFF5B7186;case "Ventas":return 0xFF1E9E6A;case "Sueldo":return 0xFF27AE60;case "Honorarios":return 0xFF2F80ED;case "Beca":return 0xFFBB6BD9;case "Reembolso":return 0xFF56CCF2;case "Intereses":return 0xFF219653;case "Renta":return 0xFFF2994A;case "Capital inicial":return 0xFF6FCF97;case "Otro ingreso":return 0xFFD9A404;default:return 0xFFF2C94C;} }
  class DonaView extends View{ Map<String,Long> datos; DonaView(Map<String,Long> d){super(MainActivity.this);datos=d;}
    protected void onDraw(Canvas cv){ super.onDraw(cv); long total=0; for(long v:datos.values())total+=v;
      Paint pt=new Paint(Paint.ANTI_ALIAS_FLAG); pt.setStyle(Paint.Style.STROKE); pt.setStrokeWidth(dp(28));
      RectF r=new RectF(dp(20),dp(20),getWidth()-dp(20),getHeight()-dp(20));
      if(total==0){pt.setColor(BORDE);cv.drawArc(r,0,360,false,pt);return;}
      float ini=-90; for(Map.Entry<String,Long> e:datos.entrySet()){float barrido=(float)(360.0*e.getValue()/total);pt.setColor(colorCat(e.getKey()));cv.drawArc(r,ini,barrido,false,pt);ini+=barrido;}
    } }
  void fila(Object[] m){
    LinearLayout c=tarjeta(); LinearLayout h=new LinearLayout(this); h.setGravity(Gravity.CENTER_VERTICAL);
    TextView ic=texto(icono((String)m[3]),24,TEXTO,false); ic.setGravity(Gravity.CENTER);
    GradientDrawable gc=new GradientDrawable(); gc.setShape(GradientDrawable.OVAL); gc.setColor(colorCat((String)m[3])&0x33FFFFFF|0x22000000); ic.setBackground(gc);
    h.addView(ic,new LinearLayout.LayoutParams(dp(48),dp(48)));
    View esp=new View(this); h.addView(esp,new LinearLayout.LayoutParams(dp(12),1));
    LinearLayout col=new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
    col.addView(texto((String)m[3]+(((String)m[4]).isEmpty()?"":" · "+m[4]),16,TEXTO,true));
    col.addView(texto(Calculos.fechaVisible((String)m[5]),13,GRIS,false)); h.addView(col,new LinearLayout.LayoutParams(0,-2,1));
    boolean ing=(int)m[1]==1;
    h.addView(texto((ing?"+":"−")+Calculos.dinero((long)m[2]),17,ing?VERDE:ROJO,true));
    c.addView(h); c.setOnClickListener(v->formulario(m)); contenido.addView(c);
  }
  void analisis(){
    Calendar cal=Calendar.getInstance(); cal.add(Calendar.DAY_OF_YEAR,-6);
    String desde=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(cal.getTime());
    bloqueBalance("ÚLTIMOS 7 DÍAS",leer("WHERE fecha>=?",new String[]{desde}));
    bloqueBalance("ESTE MES",leer("WHERE substr(fecha,1,7)=?",new String[]{hoy().substring(0,7)}));
    seccionCategoriasMes(1,"Ingresos del mes por categoría","Sin ingresos este mes.");
    seccionCategoriasMes(0,"Egresos del mes por categoría","Sin egresos este mes.");
  }
  /** Dona + barras de un tipo (ingreso/egreso) por su propia categoría. */
  void seccionCategoriasMes(int tipo,String titulo,String vacio){
    contenido.addView(texto(titulo,18,TEXTO,true));
    Map<String,Long> por=new TreeMap<>(); long max=1;
    for(Object[] m:leer("WHERE tipo=? AND substr(fecha,1,7)=?",new String[]{""+tipo,hoy().substring(0,7)})){
      String cat=Calculos.categoriaMigrada(tipo,(String)m[3]);
      long v=por.getOrDefault(cat,0L)+(long)m[2]; por.put(cat,v); max=Math.max(max,v);
    }
    if(por.isEmpty()) contenido.addView(texto(vacio,15,GRIS,false));
    else { LinearLayout dc=tarjeta(); DonaView dona=new DonaView(por);
      dc.addView(dona,new LinearLayout.LayoutParams(dp(210),dp(210)));
      dc.setGravity(Gravity.CENTER_HORIZONTAL); contenido.addView(dc); }
    for(Map.Entry<String,Long> e:por.entrySet()){
      LinearLayout c=tarjeta();
      c.addView(texto(icono(e.getKey())+" "+e.getKey()+"   "+Calculos.dinero(e.getValue()),16,TEXTO,true));
      View barra=new View(this); GradientDrawable g=new GradientDrawable(); g.setColor(colorCat(e.getKey())); g.setCornerRadius(dp(6)); barra.setBackground(g);
      int ancho=(int)((getResources().getDisplayMetrics().widthPixels-dp(80))*(e.getValue()/(double)max));
      barra.setLayoutParams(new LinearLayout.LayoutParams(Math.max(dp(12),ancho),dp(14))); c.addView(barra); contenido.addView(c);
    }
  }
  /** Chips legibles: fondo pastel del color de la categoría + texto oscuro;
      la seleccionada lleva borde grueso de su color y ✓. */
  void pintarChips(List<Button> chips,Spinner cat,String[] cats){
    int sel=cat.getSelectedItemPosition();
    for(int i=0;i<chips.size()&&i<cats.length;i++){
      int base=colorCat(cats[i]);
      int pastel=Color.rgb(
        (Color.red(base)+255*3)/4,(Color.green(base)+255*3)/4,(Color.blue(base)+255*3)/4);
      GradientDrawable g=new GradientDrawable(); g.setColor(pastel); g.setCornerRadius(dp(14));
      g.setStroke(dp(i==sel?3:1),base);
      chips.get(i).setBackground(g);
      chips.get(i).setText((i==sel?"✓ ":"")+icono(cats[i])+"\n"+cats[i]);
      chips.get(i).setContentDescription(cats[i]+(i==sel?", seleccionada":""));
    }
  }
  void formulario(Object[] m){ formulario(m,-1); }
  void formulario(Object[] m,int tipoPreset){
    LinearLayout f=new LinearLayout(this); f.setOrientation(LinearLayout.VERTICAL); f.setPadding(dp(20),dp(10),dp(20),dp(4));
    Spinner tipo=new Spinner(this); tipo.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"⬇ Egreso","⬆ Ingreso"}));
    EditText monto=new EditText(this); monto.setHint("Monto, ej. 150.50"); monto.setInputType(8194);
    Spinner cat=new Spinner(this);
    EditText nota=new EditText(this); nota.setHint("Nota (opcional)");
    EditText fecha=new EditText(this); fecha.setTag(hoy()); fecha.setText(Calculos.fechaVisible(hoy()));
    fecha.setHint("Fecha dd/mm/aa");
    fecha.setFocusable(false); fecha.setClickable(true);
    fecha.setOnClickListener(v->elegirFecha(fecha));
    int tipoInicial=m!=null?(int)m[1]:(tipoPreset>=0?tipoPreset:0);
    String catInicial=m!=null?Calculos.categoriaMigrada(tipoInicial,(String)m[3])
                             :Calculos.categoriasDe(tipoInicial)[0];
    tipo.setSelection(tipoInicial);
    if(m!=null){ monto.setText(String.format(Locale.US,"%.2f",(long)m[2]/100.0));
      nota.setText((String)m[4]);
      fecha.setTag((String)m[5]); fecha.setText(Calculos.fechaVisible((String)m[5])); }
    f.addView(tipo); f.addView(monto);
    // Categorías propias por tipo (v1.8): al cambiar Egreso/Ingreso se
    // reconstruyen el selector y las tarjetas (3 columnas, icono+nombre).
    LinearLayout zonaCats=new LinearLayout(this); zonaCats.setOrientation(LinearLayout.VERTICAL);
    List<Button> chips=new ArrayList<>();
    String[][] catsActual={Calculos.categoriasDe(tipoInicial)};
    int[] tipoActual={-1};
    java.util.function.BiConsumer<Integer,String> aplicarTipo=(t,catDeseada)->{
      tipoActual[0]=t;
      String[] cats=Calculos.categoriasDe(t); catsActual[0]=cats;
      cat.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,cats));
      int idx=catDeseada==null?-1:Arrays.asList(cats).indexOf(catDeseada);
      cat.setSelection(idx>=0?idx:0);
      zonaCats.removeAllViews(); chips.clear();
      for(int r=0;r<(cats.length+2)/3;r++){
        LinearLayout fila=new LinearLayout(this);
        for(int col=0;col<3;col++){
          int i=r*3+col;
          LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(0,dp(68),1);
          clp.setMargins(dp(3),dp(3),dp(3),dp(3));
          if(i>=cats.length){ fila.addView(new View(this),clp); continue; }
          final int idxChip=i;
          Button chip=new Button(this); chip.setAllCaps(false); chip.setTextSize(13);
          chip.setTypeface(Typeface.DEFAULT_BOLD); chip.setTextColor(TEXTO);
          chip.setGravity(Gravity.CENTER); chip.setSingleLine(false); chip.setMaxLines(2);
          chip.setEllipsize(null); chip.setIncludeFontPadding(true);
          chip.setAutoSizeTextTypeUniformWithConfiguration(10,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
          chip.setMinHeight(0); chip.setMinimumHeight(0);
          chip.setMinWidth(0); chip.setMinimumWidth(0);
          chip.setPadding(dp(2),dp(4),dp(2),dp(4));
          chip.setOnClickListener(v->{ cat.setSelection(idxChip); pintarChips(chips,cat,catsActual[0]); });
          chips.add(chip); fila.addView(chip,clp);
        }
        zonaCats.addView(fila);
      }
      pintarChips(chips,cat,cats);
    };
    aplicarTipo.accept(tipoInicial,catInicial);
    tipo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
      public void onItemSelected(AdapterView<?> p,View v,int pos,long id){
        if(pos!=tipoActual[0]) aplicarTipo.accept(pos,null);
      }
      public void onNothingSelected(AdapterView<?> p){}
    });
    cat.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
      public void onItemSelected(AdapterView<?> p,View v,int pos,long id){ pintarChips(chips,cat,catsActual[0]); }
      public void onNothingSelected(AdapterView<?> p){}
    });
    f.addView(zonaCats);
    f.addView(cat); f.addView(nota); f.addView(fecha);
    ScrollView scrollFormulario=new ScrollView(this); scrollFormulario.addView(f);
    AlertDialog.Builder d=new AlertDialog.Builder(this).setTitle(m==null?"Registrar movimiento":"Editar movimiento").setView(scrollFormulario)
      .setPositiveButton("Guardar",(x,w)->{
        try{ long cent=Calculos.parsearMonto(monto.getText().toString());
          String fechaIso=fecha.getTag() instanceof String?(String)fecha.getTag():"";
          if(!fechaIsoValida(fechaIso)) throw new IllegalArgumentException("Fecha inválida, usa dd/mm/aa");
          int tipoSel=tipo.getSelectedItemPosition();
          String catSel=(String)cat.getSelectedItem();
          if(!Calculos.categoriaValida(tipoSel,catSel))
            throw new IllegalArgumentException("Elige una categoría de "+(tipoSel==1?"ingreso":"egreso"));
          ContentValues v=new ContentValues(); v.put("tipo",tipoSel); v.put("monto",cent);
          v.put("categoria",catSel); v.put("nota",nota.getText().toString().trim()); v.put("fecha",fechaIso);
          if(m==null) db.insert("movimientos",null,v); else db.update("movimientos",v,"id=?",new String[]{""+m[0]});
          mostrar(); Toast.makeText(this,"Guardado ✅",Toast.LENGTH_SHORT).show();
        }catch(Exception e){ registrarError("guardar movimiento",e);
          Toast.makeText(this,e.getMessage()==null?"Revisa los datos":e.getMessage(),Toast.LENGTH_LONG).show(); }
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
    omitirBloqueo=true; startActivity(Intent.createChooser(i,"Exportar CSV"));
  }

  // ---------- Visualización EER de SQLite (v2.0, solo lectura) ----------
  /** Lee únicamente metadatos: tablas y PRAGMA table_info. Nunca filas. */
  String[] camposFisicosMovimientos(){
    List<String> campos=new ArrayList<>();
    Cursor c=null;
    try{
      c=db.rawQuery("PRAGMA table_info(movimientos)",null);
      int idxNombre=c.getColumnIndex("name");
      while(c.moveToNext()) campos.add(idxNombre>=0?c.getString(idxNombre):"");
    }catch(Exception e){ registrarError("leer esquema EER",e); }
    finally{ if(c!=null) c.close(); }
    return campos.toArray(new String[0]);
  }
  List<String> tablasFisicas(){
    List<String> tablas=new ArrayList<>();
    Cursor c=null;
    try{
      c=db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' ORDER BY name",null);
      while(c.moveToNext()) tablas.add(c.getString(0));
    }catch(Exception e){ registrarError("listar tablas EER",e); }
    finally{ if(c!=null) c.close(); }
    return tablas;
  }
  long totalMovimientosSeguro(){
    Cursor c=null;
    try{
      c=db.rawQuery("SELECT COUNT(*) FROM movimientos",null);
      return c.moveToFirst()?c.getLong(0):0;
    }catch(Exception e){ registrarError("contar movimientos EER",e); return 0; }
    finally{ if(c!=null) c.close(); }
  }
  class EerView extends View{
    EerView(){ super(MainActivity.this); setContentDescription(EsquemaBd.descripcionAccesible()); }
    protected void onMeasure(int anchoSpec,int altoSpec){
      int ancho=MeasureSpec.getSize(anchoSpec);
      setMeasuredDimension(ancho,dp(650));
    }
    void caja(Canvas cv,RectF r,String titulo,String[] lineas,int color){
      Paint fondo=new Paint(Paint.ANTI_ALIAS_FLAG); fondo.setColor(SUPERFICIE);
      Paint borde=new Paint(Paint.ANTI_ALIAS_FLAG); borde.setStyle(Paint.Style.STROKE);
      borde.setStrokeWidth(dp(2)); borde.setColor(color);
      cv.drawRoundRect(r,dp(18),dp(18),fondo);
      cv.drawRoundRect(r,dp(18),dp(18),borde);
      Paint cab=new Paint(Paint.ANTI_ALIAS_FLAG); cab.setColor(color);
      RectF cabR=new RectF(r.left,r.top,r.right,r.top+dp(44));
      cv.drawRoundRect(cabR,dp(18),dp(18),cab);
      cv.drawRect(r.left,r.top+dp(26),r.right,r.top+dp(44),cab);
      Paint tp=new Paint(Paint.ANTI_ALIAS_FLAG); tp.setColor(Color.WHITE);
      tp.setTextSize(dp(16)); tp.setTypeface(Typeface.DEFAULT_BOLD); tp.setTextAlign(Paint.Align.CENTER);
      cv.drawText(titulo,r.centerX(),r.top+dp(29),tp);
      Paint lp=new Paint(Paint.ANTI_ALIAS_FLAG); lp.setColor(TEXTO); lp.setTextSize(dp(13));
      float y=r.top+dp(70);
      for(String linea:lineas){ cv.drawText(linea,r.left+dp(14),y,lp); y+=dp(22); }
    }
    void relacion(Canvas cv,float x1,float y1,float x2,float y2,String etiqueta){
      Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); p.setColor(AZUL); p.setStrokeWidth(dp(2));
      p.setPathEffect(new DashPathEffect(new float[]{dp(7),dp(6)},0));
      cv.drawLine(x1,y1,x2,y2,p);
      Paint t=new Paint(Paint.ANTI_ALIAS_FLAG); t.setColor(AZUL); t.setTextSize(dp(14));
      t.setTypeface(Typeface.DEFAULT_BOLD); t.setTextAlign(Paint.Align.CENTER);
      float mx=(x1+x2)/2,my=(y1+y2)/2;
      Paint chip=new Paint(Paint.ANTI_ALIAS_FLAG); chip.setColor(FONDO);
      RectF r=new RectF(mx-dp(34),my-dp(16),mx+dp(34),my+dp(8));
      cv.drawRoundRect(r,dp(10),dp(10),chip);
      cv.drawText(etiqueta,mx,my,t);
    }
    protected void onDraw(Canvas cv){
      super.onDraw(cv);
      float w=getWidth(), margen=dp(4), mitad=w/2;
      RectF tipo=new RectF(margen,dp(8),mitad-dp(10),dp(132));
      RectF categoria=new RectF(mitad+dp(10),dp(8),w-margen,dp(132));
      RectF movimiento=new RectF(margen,dp(230),w-margen,dp(492));
      RectF interna=new RectF(margen,dp(540),w-margen,dp(642));
      relacion(cv,tipo.right,dp(70),categoria.left,dp(70),"1 : N");
      relacion(cv,tipo.centerX(),tipo.bottom,mitad-dp(70),movimiento.top,"1 : N");
      relacion(cv,categoria.centerX(),categoria.bottom,mitad+dp(70),movimiento.top,"1 : N");
      caja(cv,tipo,"TIPO · concepto",new String[]{"0 = egreso","1 = ingreso","catálogo en código"},AZUL);
      caja(cv,categoria,"CATEGORIA · concepto",new String[]{"egreso: 7 categorías","ingreso: 9 categorías","catálogo en código"},ACENTO);
      caja(cv,movimiento,"MOVIMIENTO · tabla movimientos",new String[]{
        "🔑 id · INTEGER · PK AUTOINCREMENT",
        "tipo · INTEGER · 0 egreso / 1 ingreso",
        "monto · INTEGER · centavos enteros",
        "categoria · TEXT · nombre elegido",
        "nota · TEXT · opcional",
        "fecha · TEXT · ISO AAAA-MM-DD",
        "Sin llaves foráneas físicas (FK)"
      },VERDE);
      caja(cv,interna,"sqlite_sequence · interna",new String[]{
        "La crea SQLite por AUTOINCREMENT","No es una entidad de negocio"
      },GRIS);
    }
  }
  void baseDatos(){
    Button volver=boton("← Volver a Configuración",AZUL);
    volver.setOnClickListener(v->{ pantalla="ajustes"; mostrar(); });
    contenido.addView(volver);
    contenido.addView(texto("🗄️ Base de datos SQLite",22,TEXTO,true));
    contenido.addView(texto("Diagrama EER de gastos.db · solo lectura",15,GRIS,false));
    LinearLayout resumen=tarjeta();
    String[] campos=camposFisicosMovimientos();
    boolean coincide=EsquemaBd.camposCoinciden(campos);
    resumen.addView(texto("Archivo: gastos.db (almacenamiento privado de la app)",15,TEXTO,true));
    resumen.addView(texto("Tablas físicas detectadas: "+String.join(", ",tablasFisicas()),14,GRIS,false));
    resumen.addView(texto("Registros en movimientos: "+totalMovimientosSeguro(),14,GRIS,false));
    resumen.addView(texto(coincide
      ?"✅ Esquema verificado con PRAGMA table_info(movimientos)."
      :"⚠️ El esquema leído no coincide con el modelo esperado.",14,coincide?VERDE:ROJO,true));
    resumen.addView(texto("Esta pantalla no muestra montos, notas ni fechas de tus movimientos.",13,GRIS,false));
    contenido.addView(resumen);

    LinearLayout diagrama=tarjeta();
    diagrama.addView(texto("Diagrama EER (entidad–relación)",18,TEXTO,true));
    diagrama.addView(texto("Líneas punteadas = relaciones conceptuales. No son FK físicas en SQLite.",13,GRIS,false));
    EerView eer=new EerView();
    diagrama.addView(eer,new LinearLayout.LayoutParams(-1,dp(650)));
    contenido.addView(diagrama);

    LinearLayout relaciones=tarjeta();
    relaciones.addView(texto("Relaciones y cardinalidades",18,TEXTO,true));
    for(int i=0;i<EsquemaBd.RELACIONES.length;i++){
      relaciones.addView(texto("• "+EsquemaBd.RELACIONES[i],15,TEXTO,true));
      relaciones.addView(texto("  "+EsquemaBd.RELACIONES_DETALLE[i],13,GRIS,false));
    }
    contenido.addView(relaciones);

    LinearLayout camposCard=tarjeta();
    camposCard.addView(texto("Campos físicos de movimientos",18,TEXTO,true));
    for(int i=0;i<EsquemaBd.CAMPOS_MOVIMIENTOS.length;i++){
      String campo=EsquemaBd.CAMPOS_MOVIMIENTOS[i];
      camposCard.addView(texto((EsquemaBd.esPk(campo)?"🔑 ":"• ")+campo+" · "+
        EsquemaBd.TIPOS_MOVIMIENTOS[i]+" · "+EsquemaBd.DETALLE_MOVIMIENTOS[i],14,TEXTO,false));
    }
    camposCard.addView(texto("Preferencias como tema, PIN y saldo visible viven en SharedPreferences ajustes, fuera de SQLite.",13,GRIS,false));
    contenido.addView(camposCard);
  }

  // ---------- Ajustes ----------
  Switch interruptor(String etiqueta,boolean valor,java.util.function.Consumer<Boolean> alCambiar){
    LinearLayout h=new LinearLayout(this); h.setGravity(Gravity.CENTER_VERTICAL);
    TextView t=texto(etiqueta,16,TEXTO,false); h.addView(t,new LinearLayout.LayoutParams(0,-2,1));
    Switch sw=new Switch(this); sw.setChecked(valor);
    sw.setOnCheckedChangeListener((v,checked)->alCambiar.accept(checked));
    h.addView(sw); return sw;
  }
  /** Tarjeta desplegable de Configuración (v1.7): encabezado tocable con
      chevron; el estado abierto/cerrado se recuerda en ajustes. Devuelve
      el cuerpo donde van las opciones de la categoría. */
  LinearLayout tarjetaDesplegable(String clave,String titulo,boolean abiertaPorDefecto){
    LinearLayout card=tarjeta();
    LinearLayout cuerpo=new LinearLayout(this); cuerpo.setOrientation(LinearLayout.VERTICAL);
    boolean abierta=prefs.getBoolean("ajustes_abierto_"+clave,abiertaPorDefecto);
    cuerpo.setVisibility(abierta?View.VISIBLE:View.GONE);
    Button cabecera=new Button(this);
    cabecera.setAllCaps(false); cabecera.setTextSize(17); cabecera.setTextColor(TEXTO);
    cabecera.setTypeface(Typeface.DEFAULT_BOLD); cabecera.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
    cabecera.setBackgroundColor(Color.TRANSPARENT);
    cabecera.setMinHeight(0); cabecera.setMinimumHeight(0);
    cabecera.setPadding(0,dp(4),0,dp(4));
    cabecera.setText(titulo+"   "+(abierta?"▾":"▸"));
    cabecera.setContentDescription(titulo+(abierta?", desplegada":", contraída"));
    cabecera.setOnClickListener(v->{
      boolean nueva=cuerpo.getVisibility()!=View.VISIBLE;
      cuerpo.setVisibility(nueva?View.VISIBLE:View.GONE);
      cabecera.setText(titulo+"   "+(nueva?"▾":"▸"));
      cabecera.setContentDescription(titulo+(nueva?", desplegada":", contraída"));
      prefs.edit().putBoolean("ajustes_abierto_"+clave,nueva).apply();
    });
    card.addView(cabecera,new LinearLayout.LayoutParams(-1,dp(48)));
    card.addView(cuerpo);
    contenido.addView(card);
    return cuerpo;
  }
  void ajustes(){
    contenido.addView(texto("⚙️ Configuración",20,TEXTO,true));
    LinearLayout per=tarjetaDesplegable("personalizacion","🎨 Personalización",true);
    per.addView(texto("Cómo se ve tu ventana principal. El ojo 👁️ de Inicio hace lo mismo que el primer interruptor.",14,GRIS,false));
    per.addView(texto("Colores de la app",16,TEXTO,true));
    per.addView(texto("Elige un tema: se aplica al instante en toda la app y se recuerda al cerrar. Todos mantienen texto legible (contraste AA).",13,GRIS,false));
    for(int r=0;r<(Temas.PALETAS.length+1)/2;r++){
      LinearLayout filaTema=new LinearLayout(this);
      for(int col=0;col<2;col++){
        int i=r*2+col;
        LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,dp(56),1);
        tp.setMargins(dp(3),dp(4),dp(3),dp(4));
        if(i>=Temas.PALETAS.length){ filaTema.addView(new View(this),tp); continue; }
        Temas.Paleta pal=Temas.PALETAS[i];
        boolean sel=pal.clave.equals(paleta.clave);
        Button btnTema=new Button(this);
        btnTema.setText((sel?"✓ ":"")+pal.nombre); btnTema.setAllCaps(false);
        btnTema.setTextSize(14); btnTema.setTextColor(Color.WHITE);
        btnTema.setTypeface(Typeface.DEFAULT_BOLD);
        btnTema.setMinWidth(0); btnTema.setMinimumWidth(0);
        btnTema.setContentDescription("Tema "+pal.nombre+(sel?", elegido":""));
        GradientDrawable gt=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
          new int[]{pal.primario,pal.acento});
        gt.setCornerRadius(dp(16));
        if(sel) gt.setStroke(dp(3),TEXTO);
        btnTema.setBackground(gt);
        btnTema.setOnClickListener(v->{
          prefs.edit().putString("tema",pal.clave).apply();
          cargarTema(); interfazCreada=false; crearInterfaz();
          Toast.makeText(this,"Tema "+pal.nombre+" 🎨",Toast.LENGTH_SHORT).show();
        });
        filaTema.addView(btnTema,tp);
      }
      per.addView(filaTema);
    }
    LinearLayout filaSaldoVis=new LinearLayout(this);
    interruptorEn(filaSaldoVis,"Mostrar saldo en la ventana principal",saldoVisible(),checked->{
      prefs.edit().putBoolean("saldo_visible",checked).apply();
      Toast.makeText(this,checked?"Saldo visible 👁️":"Saldo oculto 🙈",Toast.LENGTH_SHORT).show();
    });
    per.addView(filaSaldoVis);
    LinearLayout filaDetalle=new LinearLayout(this);
    interruptorEn(filaDetalle,"Al ocultar el saldo, ocultar también ingresos, egresos y hoy",
      ocultarDetalleSaldo(),
      checked->prefs.edit().putBoolean("ocultar_detalle_saldo",checked).apply());
    per.addView(filaDetalle);
    per.addView(texto("Tu elección se recuerda aunque cierres la app. Los movimientos de hoy siguen visibles en la lista.",13,GRIS,false));

    LinearLayout seg=tarjetaDesplegable("seguridad","🔐 Seguridad",true);
    boolean tienePin=prefs.contains("pin_hash");
    seg.addView(texto(tienePin?"PIN configurado. Al abrir se pedirá huella (si el equipo la tiene) o tu PIN."
                                :"Sin PIN todavía. Configura un PIN para poder activar el bloqueo.",14,GRIS,false));
    LinearLayout filaSeg=new LinearLayout(this);
    interruptorEn(filaSeg,"Bloqueo con huella / PIN al abrir",bloqueoActivo(),checked->{
      if(checked&&!prefs.contains("pin_hash")){
        Toast.makeText(this,"Primero configura un PIN",Toast.LENGTH_LONG).show(); mostrar(); return;
      }
      prefs.edit().putBoolean("bloqueo",checked).apply();
      Toast.makeText(this,checked?"Bloqueo activado 🔐":"Bloqueo desactivado",Toast.LENGTH_SHORT).show();
    });
    seg.addView(filaSeg);
    LinearLayout filaCap=new LinearLayout(this);
    interruptorEn(filaCap,"Bloquear capturas de pantalla",capturasBloqueadas(),checked->{
      prefs.edit().putBoolean("bloquear_capturas",checked).apply(); aplicarCapturas();
      Toast.makeText(this,checked?"Capturas bloqueadas 🚫":"Capturas permitidas 📸",Toast.LENGTH_SHORT).show();
    });
    seg.addView(filaCap);
    seg.addView(texto("Por defecto las capturas están permitidas. Activa esto solo si quieres impedirlas.",13,GRIS,false));
    Button btnPin=boton(tienePin?"Cambiar PIN":"Configurar PIN",AZUL);
    btnPin.setOnClickListener(v->dialogoPin()); seg.addView(btnPin);

    LinearLayout act=tarjetaDesplegable("actualizaciones","⬆️ Actualizaciones",false);
    act.addView(texto("Versión instalada: "+VERSION,15,TEXTO,false));
    act.addView(texto("Novedades de esta versión (v"+VERSION+"):",14,TEXTO,true));
    act.addView(texto(NOVEDADES,14,GRIS,false));
    String ultimo=prefs.getString("ultimo_chequeo","");
    act.addView(texto(ultimo.isEmpty()?"Sin revisión todavía.":"Última revisión: "+ultimo,14,GRIS,false));
    LinearLayout filaAct=new LinearLayout(this);
    interruptorEn(filaAct,"Buscar actualización automáticamente al abrir",
      prefs.getBoolean("auto_actualizar",true),
      checked->prefs.edit().putBoolean("auto_actualizar",checked).apply());
    act.addView(filaAct);
    Button btnBuscar=boton("Buscar actualización ahora",VERDE);
    btnBuscar.setOnClickListener(v->buscarActualizacion(true)); act.addView(btnBuscar);
    act.addView(texto("Se revisa GitHub Releases (josue5793/control-gastos-diarios, público). Solo código, sin tus datos.",13,GRIS,false));

    LinearLayout logsCard=tarjetaDesplegable("logs","🧾 LOGS de errores",false);
    String logs=leerLogs();
    logsCard.addView(texto(logs.isEmpty()?"Sin errores registrados. ✅"
      :"Hay errores registrados ("+Math.max(1,logs.length()/1024)+" KB). Puedes verlos, copiarlos o enviarlos.",14,GRIS,false));
    LinearLayout filaLogs=new LinearLayout(this);
    Button btnVer=boton("Ver",AZUL); btnVer.setOnClickListener(v->verLogs());
    Button btnCopiar=boton("Copiar",VERDE); btnCopiar.setOnClickListener(v->copiarLogs());
    Button btnEnviar=boton("Enviar",AZUL); btnEnviar.setOnClickListener(v->enviarLogs());
    Button btnBorrar=boton("Borrar",ROJO);
    btnBorrar.setOnClickListener(v->{ archivoLogs().delete(); mostrar();
      Toast.makeText(this,"LOGS borrados",Toast.LENGTH_SHORT).show(); });
    for(Button b:new Button[]{btnVer,btnCopiar,btnEnviar,btnBorrar}){
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1); lp.setMargins(dp(2),dp(6),dp(2),0);
      filaLogs.addView(b,lp);
    }
    logsCard.addView(filaLogs);

    LinearLayout datos=tarjetaDesplegable("datos","🗂️ Datos",false);
    datos.addView(texto("Movimientos guardados: "+leer("",null).size()+" · Datos locales en este teléfono, sin cuenta ni servidor.",14,GRIS,false));
    Button btnEer=boton("Ver diagrama EER de la BD",ACENTO);
    btnEer.setContentDescription("Ver diagrama EER de la base de datos SQLite, solo lectura");
    btnEer.setOnClickListener(v->{ pantalla="base_datos"; mostrar(); }); datos.addView(btnEer);
    datos.addView(texto("Solo lectura: muestra estructura y relaciones, sin montos ni notas.",13,GRIS,false));
    Button btnCsv=boton("Exportar CSV",AZUL); btnCsv.setOnClickListener(v->exportar()); datos.addView(btnCsv);
    contenido.addView(texto("Gastos Diarios v"+VERSION,13,GRIS,false));
  }
  void interruptorEn(LinearLayout padre,String etiqueta,boolean valor,java.util.function.Consumer<Boolean> alCambiar){
    padre.setGravity(Gravity.CENTER_VERTICAL); padre.setPadding(0,dp(10),0,dp(10));
    padre.addView(texto(etiqueta,16,TEXTO,false),new LinearLayout.LayoutParams(0,-2,1));
    Switch sw=new Switch(this); sw.setChecked(valor);
    sw.setOnCheckedChangeListener((v,checked)->alCambiar.accept(checked));
    padre.addView(sw);
  }
  void dialogoPin(){
    LinearLayout f=new LinearLayout(this); f.setOrientation(LinearLayout.VERTICAL); f.setPadding(dp(20),dp(10),dp(20),dp(4));
    EditText p1=new EditText(this); p1.setHint("PIN nuevo (4 a 6 dígitos)"); p1.setInputType(18);
    EditText p2=new EditText(this); p2.setHint("Repite el PIN"); p2.setInputType(18);
    f.addView(p1); f.addView(p2);
    new AlertDialog.Builder(this).setTitle("PIN de la app").setView(f)
      .setPositiveButton("Guardar",(x,w)->{
        String a=p1.getText().toString().trim(), b=p2.getText().toString().trim();
        if(!Seguridad.pinValido(a)){ Toast.makeText(this,"PIN de 4 a 6 dígitos",Toast.LENGTH_LONG).show(); return; }
        if(!a.equals(b)){ Toast.makeText(this,"Los PIN no coinciden",Toast.LENGTH_LONG).show(); return; }
        String sal=Seguridad.nuevaSal();
        prefs.edit().putString("pin_sal",sal).putString("pin_hash",Seguridad.hashPin(a,sal))
          .remove("pin_intentos").remove("pin_bloqueo_hasta_ms").apply();
        Toast.makeText(this,"PIN guardado ✅",Toast.LENGTH_SHORT).show(); mostrar();
      }).setNegativeButton("Cancelar",null).show();
  }

  // ---------- Bloqueo ----------
  void mostrarBloqueo(){
    interfazCreada=false;
    LinearLayout raiz=new LinearLayout(this); raiz.setOrientation(LinearLayout.VERTICAL);
    raiz.setGravity(Gravity.CENTER); raiz.setBackgroundColor(FONDO); raiz.setPadding(dp(32),dp(32),dp(32),dp(32));
    raiz.addView(texto("🔐",56,TEXTO,false));
    raiz.addView(texto("Gastos Diarios",26,TEXTO,true));
    raiz.addView(texto("Desbloquea con tu huella o tu PIN",15,GRIS,false));
    EditText pin=new EditText(this); pin.setHint("PIN"); pin.setInputType(18); pin.setGravity(Gravity.CENTER);
    raiz.addView(pin,new LinearLayout.LayoutParams(-1,-2));
    Button entrar=boton("Entrar con PIN",AZUL);
    entrar.setOnClickListener(v->{
      long esperaMs=prefs.getLong("pin_bloqueo_hasta_ms",0)-System.currentTimeMillis();
      if(esperaMs>0){
        Toast.makeText(this,"Demasiados intentos. Espera "+((esperaMs+999)/1000)+" s o usa tu huella",Toast.LENGTH_LONG).show();
        return;
      }
      if(Seguridad.pinCorrecto(pin.getText().toString().trim(),
          prefs.getString("pin_sal",null),prefs.getString("pin_hash",null))){
        prefs.edit().remove("pin_intentos").remove("pin_bloqueo_hasta_ms").apply();
        desbloquear();
      } else {
        int intentos=prefs.getInt("pin_intentos",0)+1;
        long esperaSeg=Seguridad.esperaPinSegundos(intentos);
        prefs.edit().putInt("pin_intentos",intentos)
          .putLong("pin_bloqueo_hasta_ms",System.currentTimeMillis()+esperaSeg*1000L).apply();
        Toast.makeText(this,esperaSeg>0
          ?"PIN incorrecto. Espera "+esperaSeg+" s para reintentar"
          :"PIN incorrecto",Toast.LENGTH_LONG).show();
      }
    });
    raiz.addView(entrar,new LinearLayout.LayoutParams(-1,dp(52)));
    Button huella=boton("Usar huella / bloqueo del equipo",VERDE);
    huella.setOnClickListener(v->autenticarBiometria());
    raiz.addView(huella,new LinearLayout.LayoutParams(-1,dp(52)));
    setContentView(raiz);
    autenticarBiometria();
  }
  void desbloquear(){ desbloqueado=true; crearInterfaz(); buscarActualizacion(false); }
  void autenticarBiometria(){
    if(Build.VERSION.SDK_INT<28){ return; }
    try{
      BiometricManager bm=(BiometricManager)getSystemService(BIOMETRIC_SERVICE);
      int puede=Build.VERSION.SDK_INT>=30
        ? bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG|BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        : bm.canAuthenticate();
      if(puede!=BiometricManager.BIOMETRIC_SUCCESS) return;
      BiometricPrompt.Builder b=new BiometricPrompt.Builder(this)
        .setTitle("Gastos Diarios").setSubtitle("Confirma que eres tú");
      if(Build.VERSION.SDK_INT>=30)
        b.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG|BiometricManager.Authenticators.DEVICE_CREDENTIAL);
      else b.setNegativeButton("Usar PIN",getMainExecutor(),(d,w)->{});
      autenticando=true;
      b.build().authenticate(new CancellationSignal(),getMainExecutor(),
        new BiometricPrompt.AuthenticationCallback(){
          public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r){ autenticando=false;
            prefs.edit().remove("pin_intentos").remove("pin_bloqueo_hasta_ms").apply(); desbloquear(); }
          public void onAuthenticationError(int codigo,CharSequence msg){ autenticando=false; }
          public void onAuthenticationFailed(){ }
        });
    }catch(Exception e){ autenticando=false; registrarError("biometría",e); }
  }

  // ---------- Actualizador (GitHub Releases) ----------
  void buscarActualizacion(boolean manual){
    if(!manual&&!prefs.getBoolean("auto_actualizar",true)) return;
    long ahora=System.currentTimeMillis();
    if(!manual&&ahora-prefs.getLong("ultimo_chequeo_ms",0)<24L*3600*1000) return;
    ProgressDialog progreso=null;
    if(manual){ progreso=new ProgressDialog(this); progreso.setMessage("Buscando actualización…"); progreso.setCancelable(false); progreso.show(); }
    final ProgressDialog pd=progreso;
    new Thread(()->{
      String error=null; String tag=null,urlApk=null,notas="";
      try{
        HttpURLConnection c=(HttpURLConnection)new URL(URL_RELEASES).openConnection();
        c.setConnectTimeout(10000); c.setReadTimeout(15000);
        c.setRequestProperty("Accept","application/vnd.github+json");
        c.setRequestProperty("User-Agent","GastosDiarios/"+VERSION);
        int codigo=c.getResponseCode();
        if(codigo==404) error="GitHub respondió 404: el repositorio es privado y no se puede descargar sin sesión. Hazlo público o usa un canal público.";
        else if(codigo!=200) error="GitHub respondió "+codigo;
        else{
          String cuerpo=leerTodo(c.getInputStream());
          JSONObject rel=new JSONObject(cuerpo);
          tag=rel.optString("tag_name",""); notas=rel.optString("body","");
          JSONArray assets=rel.optJSONArray("assets");
          if(assets!=null) for(int i=0;i<assets.length();i++){
            JSONObject a=assets.getJSONObject(i);
            if(a.optString("name","").toLowerCase().endsWith(".apk")) urlApk=a.optString("browser_download_url","");
          }
          if(urlApk==null||urlApk.isEmpty()) error="La release "+tag+" no trae APK adjunto.";
        }
      }catch(Exception e){ registrarError("buscar actualización",e); error="Sin conexión o error de red: "+e.getMessage(); }
      final String eF=error,tagF=tag,urlF=urlApk,notasF=notas;
      runOnUiThread(()->{
        if(pd!=null) pd.dismiss();
        prefs.edit().putLong("ultimo_chequeo_ms",System.currentTimeMillis())
          .putString("ultimo_chequeo",new SimpleDateFormat("dd/MM/yy HH:mm",Locale.US).format(new Date())).apply();
        if(eF!=null){ if(manual) dialogo("Actualización",eF); if(pantalla.equals("ajustes")) mostrar(); return; }
        if(VersionUtil.esMasNueva(tagF,VERSION)){
          String textoNotas=notasF.length()>400?notasF.substring(0,400)+"…":notasF;
          new AlertDialog.Builder(this).setTitle("Nueva versión "+tagF)
            .setMessage("Tienes la "+VERSION+".\n\n"+textoNotas)
            .setPositiveButton("Descargar e instalar",(x,w)->descargarEInstalar(urlF))
            .setNegativeButton("Después",null).show();
        }else if(manual) dialogo("Actualización","Ya tienes la última versión ("+VERSION+").");
        if(pantalla.equals("ajustes")) mostrar();
      });
    }).start();
  }
  String leerTodo(InputStream in) throws Exception{
    ByteArrayOutputStream out=new ByteArrayOutputStream(); byte[] buf=new byte[8192]; int n;
    while((n=in.read(buf))>0) out.write(buf,0,n);
    return new String(out.toByteArray(),StandardCharsets.UTF_8);
  }
  void dialogo(String titulo,String mensaje){
    new AlertDialog.Builder(this).setTitle(titulo).setMessage(mensaje).setPositiveButton("OK",null).show();
  }
  void descargarEInstalar(String url){
    if(Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){
      omitirBloqueo=true;
      Toast.makeText(this,"Permite instalar apps desde Gastos Diarios y vuelve a intentarlo",Toast.LENGTH_LONG).show();
      startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:"+getPackageName())));
      return;
    }
    ProgressDialog pd=new ProgressDialog(this); pd.setMessage("Descargando actualización…");
    pd.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL); pd.setCancelable(false); pd.show();
    new Thread(()->{
      String error=null; File destino=new File(getCacheDir(),"gastos-actualizacion.apk");
      try{
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(15000); c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent","GastosDiarios/"+VERSION);
        int total=c.getContentLength();
        try(InputStream in=c.getInputStream(); FileOutputStream out=new FileOutputStream(destino)){
          byte[] buf=new byte[16384]; int n; long leido=0;
          while((n=in.read(buf))>0){ out.write(buf,0,n); leido+=n;
            final int pct=total>0?(int)(leido*100/total):0;
            runOnUiThread(()->pd.setProgress(pct));
          }
        }
        error=verificarApk(destino);
      }catch(Exception e){ registrarError("descargar actualización",e); error="No se pudo descargar: "+e.getMessage(); }
      final String eF=error;
      runOnUiThread(()->{ pd.dismiss();
        if(eF!=null) dialogo("Actualización",eF); else instalar(destino); });
    }).start();
  }
  String verificarApk(File apk){
    try{
      PackageManager pm=getPackageManager();
      int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
      PackageInfo nuevo=pm.getPackageArchiveInfo(apk.getAbsolutePath(),flags);
      if(nuevo==null) return "El archivo descargado no es un APK válido.";
      if(!getPackageName().equals(nuevo.packageName)) return "El APK es de otra app ("+nuevo.packageName+"). No se instala.";
      long codigoNuevo=Build.VERSION.SDK_INT>=28?nuevo.getLongVersionCode():nuevo.versionCode;
      if(codigoNuevo<=VERSION_CODE) return "El APK no es más nuevo que la versión instalada.";
      PackageInfo actual=pm.getPackageInfo(getPackageName(),flags);
      java.util.Set<String> firmasActuales=firmas(actual), firmasNuevas=firmas(nuevo);
      if(firmasActuales.isEmpty()||!firmasActuales.equals(firmasNuevas))
        return "La firma del APK no coincide con la instalada. No se instala por seguridad.";
      return null;
    }catch(Exception e){ registrarError("verificar APK",e); return "No se pudo verificar el APK: "+e.getMessage(); }
  }
  java.util.Set<String> firmas(PackageInfo pi){
    java.util.Set<String> r=new HashSet<>();
    try{
      Signature[] sigs=null;
      if(Build.VERSION.SDK_INT>=28&&pi.signingInfo!=null) sigs=pi.signingInfo.getApkContentsSigners();
      else sigs=pi.signatures;
      if(sigs!=null) for(Signature s:sigs){
        byte[] d=java.security.MessageDigest.getInstance("SHA-256").digest(s.toByteArray());
        StringBuilder sb=new StringBuilder(); for(byte x:d) sb.append(String.format("%02x",x));
        r.add(sb.toString());
      }
    }catch(Exception e){}
    return r;
  }
  void instalar(File apk){
    try{
      PackageInstaller instalador=getPackageManager().getPackageInstaller();
      PackageInstaller.SessionParams params=new PackageInstaller.SessionParams(
        PackageInstaller.SessionParams.MODE_FULL_INSTALL);
      params.setAppPackageName(getPackageName());
      int sesionId=instalador.createSession(params);
      PackageInstaller.Session sesion=instalador.openSession(sesionId);
      try(OutputStream out=sesion.openWrite("gastos.apk",0,apk.length());
          InputStream in=new FileInputStream(apk)){
        byte[] buf=new byte[16384]; int n;
        while((n=in.read(buf))>0) out.write(buf,0,n);
        sesion.fsync(out);
      }
      Intent resultado=new Intent(this,MainActivity.class);
      resultado.setAction("com.josue.gastos.INSTALACION");
      int flags=PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0);
      PendingIntent pi=PendingIntent.getActivity(this,sesionId,resultado,flags);
      omitirBloqueo=true;
      sesion.commit(pi.getIntentSender()); sesion.close();
    }catch(Exception e){ registrarError("instalar actualización",e); dialogo("Actualización","No se pudo iniciar la instalación: "+e.getMessage()); }
  }
  void manejarResultadoInstalacion(Intent i){
    if(i==null||!"com.josue.gastos.INSTALACION".equals(i.getAction())) return;
    int estado=i.getIntExtra(PackageInstaller.EXTRA_STATUS,-999);
    if(estado==PackageInstaller.STATUS_PENDING_USER_ACTION){
      Intent confirmacion=i.getParcelableExtra(Intent.EXTRA_INTENT);
      if(confirmacion!=null){ omitirBloqueo=true; startActivity(confirmacion); }
    }else if(estado==PackageInstaller.STATUS_SUCCESS){
      Toast.makeText(this,"Actualizado ✅",Toast.LENGTH_LONG).show();
    }else if(estado!=-999){
      String msg=i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
      dialogo("Actualización","La instalación no se completó"+(msg==null?"":": "+msg));
    }
  }

}
