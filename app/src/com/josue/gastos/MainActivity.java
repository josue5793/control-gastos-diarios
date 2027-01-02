package com.josue.gastos;
import android.app.*;
import android.accounts.*;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.graphics.pdf.PdfDocument;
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
    "• Inicia sesión con Google para ver tu nombre y foto de perfil al principio de la app; tus datos siguen locales y funciona offline.\n"+
    "• La meta de ahorro tiene su propio menú 🐷 Ahorro, fuera de la ventana principal.\n"+
    "• Saldo con fuente ajustada: mostrar u ocultar ya no cambia el tamaño del texto.\n"+
    "• Encabezado limpio, sin la leyenda anterior.";
  static final int VERDE=0xFF047857, ROJO=0xFFB91C1C;
  // Colores del tema elegido (v1.9): se cargan de Temas según ajustes.
  Temas.Paleta paleta; int AZUL,TEXTO,GRIS,ACENTO,FONDO,SUPERFICIE,BORDE;
  List<Button> navBotones=new ArrayList<>();
  // v2.1: estado de filtro, importación CSV y PDF pendiente.
  String filtroTexto="", filtroCategoria=""; int filtroTipo=-1;
  int modoImportacion=0; // 0 agregar sin duplicados, 1 restaurar (reemplaza)
  static final int REQ_IMPORTAR_CSV=2101, REQ_PDF_MES=2102, REQ_GOOGLE=2201, REQ_GOOGLE_AUTH=2202;
  String correoGooglePendiente=null;
  Map<String,String> iconosPersonalizados=new HashMap<>();
  Map<String,Integer> coloresPersonalizados=new HashMap<>();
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
    crearTablas21();
    cargarCategoriasPersonalizadas();
    migrarCategorias();
    generarRecurrentesVencidos();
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

  // ---------- Cuenta Google: nombre + foto (v2.2) ----------
  // Solo identidad para mostrar. No crea cuenta de la app, no sube
  // movimientos y no bloquea el uso: sin sesión u offline, todo sigue
  // local en SQLite y el perfil cacheado se sigue viendo.
  boolean googleConectado(){ return PerfilGoogle.correoValido(correoGoogle()); }
  String correoGoogle(){ return prefs.getString("google_correo",""); }
  String nombreGoogle(){
    return PerfilGoogle.nombreVisible(prefs.getString("google_nombre",""),correoGoogle());
  }
  File archivoFotoPerfil(){ return new File(getFilesDir(),"perfil_google.jpg"); }
  View vistaFotoPerfil(int tam){
    FrameLayout marco=new FrameLayout(this);
    TextView inicial=texto(PerfilGoogle.inicial(
      prefs.getString("google_nombre",""),correoGoogle()),22,Color.WHITE,true);
    inicial.setGravity(Gravity.CENTER);
    GradientDrawable fondo=new GradientDrawable(); fondo.setShape(GradientDrawable.OVAL);
    fondo.setColor(googleConectado()?AZUL:GRIS); inicial.setBackground(fondo);
    marco.addView(inicial,new FrameLayout.LayoutParams(-1,-1));
    File f=archivoFotoPerfil();
    if(googleConectado()&&f.exists()){
      Bitmap bmp=BitmapFactory.decodeFile(f.getAbsolutePath());
      if(bmp!=null){
        ImageView foto=new ImageView(this);
        foto.setImageBitmap(bmp); foto.setScaleType(ImageView.ScaleType.CENTER_CROP);
        foto.setContentDescription("Foto de perfil de Google");
        foto.setClipToOutline(true);
        foto.setOutlineProvider(new ViewOutlineProvider(){
          public void getOutline(View v,Outline o){ o.setOval(0,0,v.getWidth(),v.getHeight()); }
        });
        marco.addView(foto,new FrameLayout.LayoutParams(-1,-1));
      }
    }
    marco.setLayoutParams(new LinearLayout.LayoutParams(tam,tam));
    return marco;
  }
  void iniciarSesionGoogle(){
    omitirBloqueo=true;
    try{
      Intent i=AccountManager.newChooseAccountIntent(null,null,
        new String[]{"com.google"},null,null,null,null);
      startActivityForResult(i,REQ_GOOGLE);
    }catch(Exception e){
      registrarError("abrir selector de cuenta Google",e);
      dialogo("Google","No se pudo abrir el selector de cuentas de Google en este equipo. Tus datos locales siguen intactos.");
    }
  }
  void dialogoCuentaGoogle(){
    new AlertDialog.Builder(this)
      .setTitle(nombreGoogle())
      .setMessage(correoGoogle()+"\n\nTu nombre y foto se guardan solo en este teléfono para mostrarlos. Tus movimientos siguen locales, sin subirse a ningún servidor.")
      .setPositiveButton("Cambiar cuenta",(x,w)->iniciarSesionGoogle())
      .setNeutralButton("Cerrar sesión",(x,w)->cerrarSesionGoogle())
      .setNegativeButton("Cancelar",null).show();
  }
  void cerrarSesionGoogle(){
    prefs.edit().remove("google_nombre").remove("google_correo")
      .remove("google_foto_url").apply();
    archivoFotoPerfil().delete();
    interfazCreada=false; crearInterfaz();
    Toast.makeText(this,"Sesión de Google cerrada. Tus datos locales no se tocaron.",Toast.LENGTH_LONG).show();
  }
  /** Pide token de perfil a la cuenta Google del equipo y trae nombre/foto. */
  void obtenerPerfilGoogle(String correo,boolean reintento){
    Toast.makeText(this,"Conectando con Google…",Toast.LENGTH_SHORT).show();
    new Thread(()->{
      try{
        Account cuenta=new Account(correo,"com.google");
        Bundle resultado=AccountManager.get(this).getAuthToken(cuenta,
          "oauth2:https://www.googleapis.com/auth/userinfo.profile"
          +" https://www.googleapis.com/auth/userinfo.email",
          null,this,null,null).getResult();
        Intent consentimiento=resultado.getParcelable(AccountManager.KEY_INTENT);
        if(consentimiento!=null){
          if(reintento) throw new Exception("Google no autorizó el perfil");
          correoGooglePendiente=correo;
          runOnUiThread(()->{ omitirBloqueo=true;
            try{ startActivityForResult(consentimiento,REQ_GOOGLE_AUTH); }
            catch(Exception e){ registrarError("consentimiento Google",e);
              dialogo("Google","No se pudo abrir la autorización de Google."); } });
          return;
        }
        String token=resultado.getString(AccountManager.KEY_AUTHTOKEN);
        if(token==null||token.isEmpty()) throw new Exception("Google no entregó token de perfil");
        HttpURLConnection c=(HttpURLConnection)new URL(
          "https://www.googleapis.com/oauth2/v3/userinfo").openConnection();
        c.setRequestProperty("Authorization","Bearer "+token);
        c.setConnectTimeout(10000); c.setReadTimeout(10000);
        if(c.getResponseCode()!=200) throw new Exception("Google respondió "+c.getResponseCode());
        JSONObject perfil=new JSONObject(leerTodo(c.getInputStream()));
        String nombre=perfil.optString("name","");
        String email=perfil.optString("email",correo);
        String foto=perfil.optString("picture","");
        if(!PerfilGoogle.correoValido(email)) email=correo;
        if(PerfilGoogle.fotoGoogleValida(foto)) descargarFotoPerfil(foto);
        else archivoFotoPerfil().delete();
        prefs.edit().putString("google_nombre",nombre)
          .putString("google_correo",email).putString("google_foto_url",foto).apply();
        runOnUiThread(()->{
          interfazCreada=false; crearInterfaz();
          Toast.makeText(this,"Hola, "+nombreGoogle()+" 👋",Toast.LENGTH_LONG).show();
        });
      }catch(Exception e){
        registrarError("obtener perfil Google",e);
        runOnUiThread(()->dialogo("Google",
          "No se pudo iniciar sesión con Google. Revisa tu conexión e inténtalo de nuevo.\n\nTus datos locales siguen intactos y puedes seguir usando la app sin sesión."));
      }
    }).start();
  }
  void descargarFotoPerfil(String url) throws Exception{
    HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
    c.setConnectTimeout(10000); c.setReadTimeout(10000);
    if(c.getResponseCode()!=200) throw new Exception("foto Google "+c.getResponseCode());
    try(InputStream in=c.getInputStream();
        FileOutputStream out=new FileOutputStream(archivoFotoPerfil())){
      byte[] buf=new byte[8192]; int n,total=0;
      while((n=in.read(buf))>0){
        total+=n; if(total>2*1024*1024) throw new Exception("foto demasiado grande");
        out.write(buf,0,n);
      }
    }
    if(BitmapFactory.decodeFile(archivoFotoPerfil().getAbsolutePath())==null){
      archivoFotoPerfil().delete();
      throw new Exception("foto de perfil no válida");
    }
  }
  void crearInterfaz(){ if(interfazCreada){ mostrar(); return; } interfazCreada=true;
    LinearLayout raiz=new LinearLayout(this); raiz.setOrientation(LinearLayout.VERTICAL); raiz.setBackgroundColor(FONDO);
    LinearLayout cab=new LinearLayout(this); cab.setPadding(dp(20),dp(18),dp(20),dp(8)); cab.setGravity(Gravity.CENTER_VERTICAL);
    // Perfil Google al principio (v2.2): foto + nombre, o invitación a entrar.
    LinearLayout perfil=new LinearLayout(this); perfil.setGravity(Gravity.CENTER_VERTICAL);
    perfil.setContentDescription(googleConectado()
      ?"Perfil de Google de "+nombreGoogle()+". Toca para cambiar o cerrar sesión"
      :"Iniciar sesión con Google");
    perfil.addView(vistaFotoPerfil(dp(52)),new LinearLayout.LayoutParams(dp(52),dp(52)));
    LinearLayout cabCol=new LinearLayout(this); cabCol.setOrientation(LinearLayout.VERTICAL);
    cabCol.setPadding(dp(12),0,dp(8),0);
    titulo=texto(googleConectado()?nombreGoogle():"💰 Gastos Diarios",20,TEXTO,true);
    titulo.setSingleLine(true); titulo.setEllipsize(android.text.TextUtils.TruncateAt.END);
    cabCol.addView(titulo);
    TextView subPerfil=texto(googleConectado()?correoGoogle():"Iniciar sesión con Google",13,GRIS,false);
    subPerfil.setSingleLine(true); subPerfil.setEllipsize(android.text.TextUtils.TruncateAt.END);
    cabCol.addView(subPerfil);
    perfil.addView(cabCol,new LinearLayout.LayoutParams(0,-2,1));
    perfil.setOnClickListener(v->{ if(googleConectado()) dialogoCuentaGoogle(); else iniciarSesionGoogle(); });
    cab.addView(perfil,new LinearLayout.LayoutParams(0,-2,1));
    Button exp=boton("CSV",AZUL); exp.setOnClickListener(v->exportar()); cab.addView(exp);
    raiz.addView(cab);
    ScrollView sc=new ScrollView(this); contenido=new LinearLayout(this); contenido.setOrientation(LinearLayout.VERTICAL); contenido.setPadding(dp(16),dp(8),dp(16),dp(16));
    sc.addView(contenido); raiz.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
    LinearLayout nav=new LinearLayout(this); nav.setBackgroundColor(SUPERFICIE); navBotones.clear(); nav.setPadding(dp(8),dp(8),dp(8),dp(12));
    nav.addView(navBtn("🏠\nInicio","inicio")); nav.addView(navBtn("🧾\nHistorial","historial"));
    Button mas=boton("＋\nRegistrar",ACENTO); mas.setTextSize(12);
    mas.setPadding(dp(2),dp(4),dp(2),dp(4));
    mas.setOnClickListener(v->formulario(null));
    nav.addView(mas,new LinearLayout.LayoutParams(0,dp(56),1.15f));
    nav.addView(navBtn("🐷\nAhorro","ahorro"));
    nav.addView(navBtn("📊\nAnálisis","analisis")); nav.addView(navBtn("⚙️\nAjustes","ajustes"));
    raiz.addView(nav); setContentView(raiz); mostrar();
  }
  int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density); }
  TextView texto(String s,int sp,int color,boolean bold){ TextView t=new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(color); if(bold)t.setTypeface(Typeface.DEFAULT_BOLD); return t; }
  Button boton(String s,int color){ Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setAllCaps(false); b.setTextSize(15);
    GradientDrawable g=new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(16)); b.setBackground(g); return b; }
  Button navBtn(String s,String p){ Button b=new Button(this); b.setText(s); b.setAllCaps(false); b.setTextSize(11);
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
        String nueva=esPersonalizada(tipo,cat)?cat:Calculos.categoriaMigrada(tipo,cat);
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
    else if(pantalla.equals("ahorro")) ahorro();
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
    TextView saldoPrincipal=texto(dineroPrincipal(tm[2]),36,Color.WHITE,true);
    saldoPrincipal.setSingleLine(true);
    saldoPrincipal.setAutoSizeTextTypeUniformWithConfiguration(22,36,1,android.util.TypedValue.COMPLEX_UNIT_SP);
    card.addView(saldoPrincipal);
    LinearLayout detalle=new LinearLayout(this);
    String[][] datosDetalle={{"⬆ Ingresos",dineroDetalle(tm[0])},{"⬇ Egresos",dineroDetalle(tm[1])},{"Hoy",dineroDetalle(th[2])}};
    for(int i=0;i<datosDetalle.length;i++){
      LinearLayout mini=new LinearLayout(this); mini.setOrientation(LinearLayout.VERTICAL);
      mini.setPadding(dp(10),dp(8),dp(10),dp(8));
      GradientDrawable gm=new GradientDrawable(); gm.setColor(0x2EFFFFFF); gm.setCornerRadius(dp(16));
      gm.setStroke(dp(1),0x4DFFFFFF); mini.setBackground(gm);
      mini.addView(texto(datosDetalle[i][0],12,Color.WHITE,false));
      TextView valor=texto(datosDetalle[i][1],14,Color.WHITE,true);
      valor.setSingleLine(true);
      valor.setAutoSizeTextTypeUniformWithConfiguration(10,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);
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
    alertasPresupuesto();
    contenido.addView(texto("Movimientos de hoy",18,TEXTO,true));
    List<Object[]> ms=leer("WHERE fecha=?",new String[]{hoy()});
    if(ms.isEmpty()) contenido.addView(texto("Sin movimientos hoy. Toca ＋ Registrar.",15,GRIS,false));
    for(Object[] m:ms) fila(m);
  }
  /** Menú aparte de ahorro (v2.2): meta, apartado e historial de apartados. */
  void ahorro(){
    contenido.addView(texto("🐷 Ahorro",20,TEXTO,true));
    tarjetaAhorro();
    contenido.addView(texto("Apartados de este mes",18,TEXTO,true));
    Cursor c=null; int n=0;
    try{
      c=db.rawQuery("SELECT monto,nota,fecha FROM ahorros WHERE mes=? ORDER BY fecha DESC,id DESC",
        new String[]{hoy().substring(0,7)});
      while(c.moveToNext()){
        n++;
        LinearLayout card=tarjeta();
        String nota=c.getString(1);
        card.addView(texto("🐷 "+Calculos.dinero(c.getLong(0))
          +(nota==null||nota.isEmpty()?"":" · "+nota),16,TEXTO,true));
        card.addView(texto(Calculos.fechaVisible(c.getString(2)),13,GRIS,false));
        contenido.addView(card);
      }
    }catch(Exception e){ registrarError("listar apartados",e); }
    finally{ if(c!=null) c.close(); }
    if(n==0) contenido.addView(texto("Aún no apartas nada este mes.",15,GRIS,false));
  }
  void historial(){
    contenido.addView(texto("Historial (toca para editar)",18,TEXTO,true));
    LinearLayout buscador=tarjeta();
    EditText buscar=new EditText(this);
    buscar.setHint("🔎 Buscar por nota, categoría o fecha dd/mm/aa");
    buscar.setText(filtroTexto); buscar.setSingleLine(true);
    buscador.addView(buscar);
    LinearLayout filaFiltros=new LinearLayout(this);
    Spinner tipoF=new Spinner(this);
    tipoF.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,
      new String[]{"Todos","Egresos","Ingresos"}));
    tipoF.setSelection(filtroTipo<0?0:(filtroTipo==0?1:2));
    List<String> catsFiltro=new ArrayList<>(); catsFiltro.add("Todas las categorías");
    for(String c:categoriasDe(0)) catsFiltro.add(c);
    for(String c:categoriasDe(1)) if(!catsFiltro.contains(c)) catsFiltro.add(c);
    Spinner catF=new Spinner(this);
    catF.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,catsFiltro));
    int idxCat=catsFiltro.indexOf(filtroCategoria); catF.setSelection(idxCat>0?idxCat:0);
    filaFiltros.addView(tipoF,new LinearLayout.LayoutParams(0,-2,1));
    filaFiltros.addView(catF,new LinearLayout.LayoutParams(0,-2,1));
    buscador.addView(filaFiltros);
    LinearLayout filaBotones=new LinearLayout(this);
    Button btnBuscar=boton("Buscar",AZUL);
    btnBuscar.setOnClickListener(v->{
      filtroTexto=buscar.getText().toString();
      int sel=tipoF.getSelectedItemPosition(); filtroTipo=sel==0?-1:(sel==1?0:1);
      filtroCategoria=catF.getSelectedItemPosition()==0?"":(String)catF.getSelectedItem();
      mostrar();
    });
    Button btnLimpiar=boton("Limpiar",GRIS);
    btnLimpiar.setOnClickListener(v->{ filtroTexto=""; filtroTipo=-1; filtroCategoria=""; mostrar(); });
    LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(0,dp(48),1); blp.rightMargin=dp(8);
    filaBotones.addView(btnBuscar,blp);
    filaBotones.addView(btnLimpiar,new LinearLayout.LayoutParams(0,dp(48),1));
    buscador.addView(filaBotones);
    contenido.addView(buscador);
    List<Object[]> todos=leer("",null), ms=new ArrayList<>();
    for(Object[] m:todos)
      if(Funciones21.coincideFiltro((int)m[1],(String)m[3],(String)m[4],(String)m[5],
          filtroTexto,filtroTipo,filtroCategoria)) ms.add(m);
    boolean filtrando=!filtroTexto.trim().isEmpty()||filtroTipo>=0||!filtroCategoria.isEmpty();
    contenido.addView(texto(filtrando?ms.size()+" de "+todos.size()+" movimientos"
      :todos.size()+" movimientos",14,GRIS,false));
    if(ms.isEmpty()) contenido.addView(texto(filtrando
      ?"Nada coincide con ese filtro. Prueba Limpiar.":"Aún no hay movimientos.",15,GRIS,false));
    for(Object[] m:ms) fila(m);
  }
  String icono(String cat){ if(cat==null) return "📌";
    String per=iconosPersonalizados.get(cat); if(per!=null) return per;
    switch(cat){case "Comida":return "🍔";case "Transporte":return "🚗";case "Casa":return "🏠";case "Salud":return "💊";case "Escuela":return "🎓";case "Trabajo":return "💼";case "Ventas":return "🛒";case "Sueldo":return "💵";case "Honorarios":return "🧾";case "Beca":return "🏅";case "Reembolso":return "↩️";case "Intereses":return "🏦";case "Renta":return "🔑";case "Capital inicial":return "🌱";case "Otro ingreso":return "💰";default:return "📌";} }
  int colorCat(String cat){ if(cat==null) return 0xFFF2C94C;
    Integer per=coloresPersonalizados.get(cat); if(per!=null) return per;
    switch(cat){case "Comida":return 0xFFF2994A;case "Transporte":return 0xFF2E6BC4;case "Casa":return 0xFF9B51E0;case "Salud":return 0xFFE05252;case "Escuela":return 0xFF00A8A8;case "Trabajo":return 0xFF5B7186;case "Ventas":return 0xFF1E9E6A;case "Sueldo":return 0xFF27AE60;case "Honorarios":return 0xFF2F80ED;case "Beca":return 0xFFBB6BD9;case "Reembolso":return 0xFF56CCF2;case "Intereses":return 0xFF219653;case "Renta":return 0xFFF2994A;case "Capital inicial":return 0xFF6FCF97;case "Otro ingreso":return 0xFFD9A404;default:return 0xFFF2C94C;} }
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
    seccionPresupuestos();
    Button btnPdf=boton("📄 Guardar resumen mensual en PDF",ACENTO);
    btnPdf.setOnClickListener(v->guardarPdfMes()); contenido.addView(btnPdf);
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
      String cat=esPersonalizada(tipo,(String)m[3])?(String)m[3]
        :Calculos.categoriaMigrada(tipo,(String)m[3]);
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
    String catInicial=m!=null?(esPersonalizada(tipoInicial,(String)m[3])?(String)m[3]
        :Calculos.categoriaMigrada(tipoInicial,(String)m[3]))
                             :categoriasDe(tipoInicial)[0];
    tipo.setSelection(tipoInicial);
    if(m!=null){ monto.setText(String.format(Locale.US,"%.2f",(long)m[2]/100.0));
      nota.setText((String)m[4]);
      fecha.setTag((String)m[5]); fecha.setText(Calculos.fechaVisible((String)m[5])); }
    f.addView(tipo); f.addView(monto);
    // Categorías propias por tipo (v1.8): al cambiar Egreso/Ingreso se
    // reconstruyen el selector y las tarjetas (3 columnas, icono+nombre).
    LinearLayout zonaCats=new LinearLayout(this); zonaCats.setOrientation(LinearLayout.VERTICAL);
    List<Button> chips=new ArrayList<>();
    String[][] catsActual={categoriasDe(tipoInicial)};
    int[] tipoActual={-1};
    java.util.function.BiConsumer<Integer,String> aplicarTipo=(t,catDeseada)->{
      tipoActual[0]=t;
      String[] cats=categoriasDe(t); catsActual[0]=cats;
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
          if(!categoriaValida21(tipoSel,catSel))
            throw new IllegalArgumentException("Elige una categoría de "+(tipoSel==1?"ingreso":"egreso"));
          ContentValues v=new ContentValues(); v.put("tipo",tipoSel); v.put("monto",cent);
          v.put("categoria",catSel); v.put("nota",nota.getText().toString().trim()); v.put("fecha",fechaIso);
          if(m==null) db.insert("movimientos",null,v); else db.update("movimientos",v,"id=?",new String[]{""+m[0]});
          mostrar();
          String alerta=m==null&&tipoSel==0?alertaPresupuestoDe(catSel):null;
          Toast.makeText(this,alerta==null?"Guardado ✅":"Guardado ✅ "+alerta,Toast.LENGTH_LONG).show();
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

  // ---------- v2.1: presupuestos, ahorro, recurrentes, categorías, CSV, PDF ----------
  /** Tablas aditivas v2.1: no se toca movimientos, datos anteriores intactos. */
  void crearTablas21(){
    try{
      db.execSQL("CREATE TABLE IF NOT EXISTS presupuestos(categoria TEXT PRIMARY KEY,limite INTEGER)");
      db.execSQL("CREATE TABLE IF NOT EXISTS recurrentes(id INTEGER PRIMARY KEY AUTOINCREMENT,tipo INTEGER,monto INTEGER,categoria TEXT,nota TEXT,frecuencia TEXT,proxima TEXT,activo INTEGER)");
      db.execSQL("CREATE TABLE IF NOT EXISTS categorias_personalizadas(nombre TEXT,tipo INTEGER,icono TEXT,color INTEGER,PRIMARY KEY(nombre,tipo))");
      db.execSQL("CREATE TABLE IF NOT EXISTS ahorros(id INTEGER PRIMARY KEY AUTOINCREMENT,mes TEXT,monto INTEGER,nota TEXT,fecha TEXT)");
    }catch(Exception e){ registrarError("crear tablas v2.1",e); }
  }
  void cargarCategoriasPersonalizadas(){
    iconosPersonalizados.clear(); coloresPersonalizados.clear();
    Cursor c=null;
    try{
      c=db.rawQuery("SELECT nombre,icono,color FROM categorias_personalizadas",null);
      while(c.moveToNext()){
        iconosPersonalizados.put(c.getString(0),c.getString(1));
        coloresPersonalizados.put(c.getString(0),c.getInt(2));
      }
    }catch(Exception e){ registrarError("cargar categorías personalizadas",e); }
    finally{ if(c!=null) c.close(); }
  }
  boolean esPersonalizada(int tipo,String nombre){
    if(nombre==null) return false;
    Cursor c=null;
    try{
      c=db.rawQuery("SELECT 1 FROM categorias_personalizadas WHERE nombre=? AND tipo=?",
        new String[]{nombre,""+tipo});
      return c.moveToFirst();
    }catch(Exception e){ return false; }
    finally{ if(c!=null) c.close(); }
  }
  boolean categoriaValida21(int tipo,String nombre){
    return Calculos.categoriaValida(tipo,nombre)||esPersonalizada(tipo,nombre);
  }
  String[] categoriasDe(int tipo){
    List<String> r=new ArrayList<>(Arrays.asList(Calculos.categoriasDe(tipo)));
    Cursor c=null;
    try{
      c=db.rawQuery("SELECT nombre FROM categorias_personalizadas WHERE tipo=? ORDER BY nombre",
        new String[]{""+tipo});
      while(c.moveToNext()) if(!r.contains(c.getString(0))) r.add(c.getString(0));
    }catch(Exception e){ registrarError("listar categorías",e); }
    finally{ if(c!=null) c.close(); }
    return r.toArray(new String[0]);
  }
  long sumaMes(int tipo,String categoria){
    long total=0;
    for(Object[] m:leer("WHERE tipo=? AND substr(fecha,1,7)=?",
        new String[]{""+tipo,hoy().substring(0,7)})){
      String cat=esPersonalizada(tipo,(String)m[3])?(String)m[3]
        :Calculos.categoriaMigrada(tipo,(String)m[3]);
      if(categoria==null||categoria.equals(cat)) total+=(long)m[2];
    }
    return total;
  }
  Map<String,Long> presupuestos(){
    Map<String,Long> r=new TreeMap<>(); Cursor c=null;
    try{
      c=db.rawQuery("SELECT categoria,limite FROM presupuestos ORDER BY categoria",null);
      while(c.moveToNext()) r.put(c.getString(0),c.getLong(1));
    }catch(Exception e){ registrarError("leer presupuestos",e); }
    finally{ if(c!=null) c.close(); }
    return r;
  }
  String alertaPresupuestoDe(String categoria){
    Long limite=presupuestos().get(categoria);
    if(limite==null) return null;
    long usado=sumaMes(0,categoria);
    int nivel=Funciones21.nivelAlerta(usado,limite);
    if(nivel==2) return "⚠️ Presupuesto de "+categoria+" alcanzado: "
      +Calculos.dinero(usado)+" de "+Calculos.dinero(limite);
    if(nivel==1) return "⚠️ "+categoria+" va al "+Funciones21.porcentaje(usado,limite)
      +"% de su presupuesto";
    return null;
  }
  void alertasPresupuesto(){
    for(Map.Entry<String,Long> e:presupuestos().entrySet()){
      String alerta=alertaPresupuestoDe(e.getKey());
      if(alerta==null) continue;
      LinearLayout c=tarjeta();
      c.addView(texto(alerta,15,ROJO,true));
      contenido.addView(c);
    }
  }
  void seccionPresupuestos(){
    Map<String,Long> pres=presupuestos();
    if(pres.isEmpty()) return;
    contenido.addView(texto("Presupuestos del mes",18,TEXTO,true));
    for(Map.Entry<String,Long> e:pres.entrySet()){
      long usado=sumaMes(0,e.getKey());
      int pct=Funciones21.porcentaje(usado,e.getValue());
      int nivel=Funciones21.nivelAlerta(usado,e.getValue());
      LinearLayout c=tarjeta();
      c.addView(texto(icono(e.getKey())+" "+e.getKey()+"   "+Calculos.dinero(usado)
        +" / "+Calculos.dinero(e.getValue())+"  ("+pct+"%)",16,
        nivel==2?ROJO:(nivel==1?0xFFB45309:TEXTO),true));
      View barra=new View(this);
      GradientDrawable g=new GradientDrawable();
      g.setColor(nivel==2?ROJO:(nivel==1?0xFFF2994A:VERDE)); g.setCornerRadius(dp(6));
      barra.setBackground(g);
      int anchoMax=getResources().getDisplayMetrics().widthPixels-dp(80);
      barra.setLayoutParams(new LinearLayout.LayoutParams(
        Math.max(dp(12),anchoMax*Math.min(100,pct)/100),dp(14)));
      c.addView(barra);
      if(nivel>0) c.addView(texto(nivel==2?"⚠️ Presupuesto alcanzado o excedido"
        :"⚠️ Cerca del límite (80% o más)",13,ROJO,true));
      contenido.addView(c);
    }
  }
  // ----- Ahorro -----
  long metaAhorro(){ return prefs.getLong("meta_ahorro_centavos",0); }
  long apartadoMes(){
    long total=0; Cursor c=null;
    try{
      c=db.rawQuery("SELECT COALESCE(SUM(monto),0) FROM ahorros WHERE mes=?",
        new String[]{hoy().substring(0,7)});
      if(c.moveToFirst()) total=c.getLong(0);
    }catch(Exception e){ registrarError("leer ahorro",e); }
    finally{ if(c!=null) c.close(); }
    return total;
  }
  void tarjetaAhorro(){
    long meta=metaAhorro(), apartado=apartadoMes();
    LinearLayout c=tarjeta();
    c.addView(texto("🐷 Meta de ahorro · "+Funciones21.nombreMes(hoy().substring(0,7)),17,TEXTO,true));
    if(meta<=0){
      c.addView(texto("Aún sin meta. Pon una y aparta desde tus ingresos.",14,GRIS,false));
    }else{
      int pct=Funciones21.progresoAhorro(meta,apartado);
      c.addView(texto(Calculos.dinero(apartado)+" de "+Calculos.dinero(meta)+"  ("+pct+"%)",
        20,pct>=100?VERDE:AZUL,true));
      View barra=new View(this);
      GradientDrawable g=new GradientDrawable(); g.setColor(VERDE); g.setCornerRadius(dp(6));
      barra.setBackground(g);
      int anchoMax=getResources().getDisplayMetrics().widthPixels-dp(80);
      barra.setLayoutParams(new LinearLayout.LayoutParams(
        Math.max(dp(12),anchoMax*pct/100),dp(14)));
      c.addView(barra);
      long falta=Funciones21.faltante(meta,apartado);
      long balanceMes=totales(leer("WHERE substr(fecha,1,7)=?",
        new String[]{hoy().substring(0,7)}))[2];
      c.addView(texto(falta>0?"Te faltan "+Calculos.dinero(falta)
          :"🎉 Meta alcanzada este mes",15,TEXTO,true));
      c.addView(texto("Balance del mes tras apartado: "
        +Calculos.dinero(balanceMes-apartado),13,GRIS,false));
    }
    LinearLayout fila=new LinearLayout(this);
    Button apartar=boton("Apartar",VERDE); apartar.setOnClickListener(v->dialogoApartar());
    Button metaBtn=boton(meta>0?"Cambiar meta":"Poner meta",AZUL);
    metaBtn.setOnClickListener(v->dialogoMetaAhorro());
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1); lp.rightMargin=dp(8);
    fila.addView(apartar,lp); fila.addView(metaBtn,new LinearLayout.LayoutParams(0,dp(48),1));
    c.addView(fila);
    contenido.addView(c);
  }
  void dialogoMetaAhorro(){
    EditText monto=new EditText(this);
    monto.setHint("Meta mensual, ej. 1000"); monto.setInputType(8194);
    if(metaAhorro()>0) monto.setText(String.format(Locale.US,"%.2f",metaAhorro()/100.0));
    new AlertDialog.Builder(this).setTitle("🐷 Meta de ahorro mensual").setView(monto)
      .setPositiveButton("Guardar",(x,w)->{
        try{
          long cent=Calculos.parsearMonto(monto.getText().toString());
          prefs.edit().putLong("meta_ahorro_centavos",cent).apply();
          mostrar(); Toast.makeText(this,"Meta guardada 🐷",Toast.LENGTH_SHORT).show();
        }catch(Exception e){ Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show(); }
      })
      .setNeutralButton("Quitar meta",(x,w)->{
        prefs.edit().remove("meta_ahorro_centavos").apply(); mostrar(); })
      .setNegativeButton("Cancelar",null).show();
  }
  void dialogoApartar(){
    LinearLayout f=new LinearLayout(this); f.setOrientation(LinearLayout.VERTICAL);
    f.setPadding(dp(20),dp(10),dp(20),dp(4));
    EditText monto=new EditText(this); monto.setHint("Cantidad a apartar"); monto.setInputType(8194);
    EditText nota=new EditText(this); nota.setHint("Nota (opcional)");
    f.addView(monto); f.addView(nota);
    new AlertDialog.Builder(this).setTitle("🐷 Apartar para tu meta").setView(f)
      .setPositiveButton("Apartar",(x,w)->{
        try{
          long cent=Calculos.parsearMonto(monto.getText().toString());
          ContentValues v=new ContentValues();
          v.put("mes",hoy().substring(0,7)); v.put("monto",cent);
          v.put("nota",nota.getText().toString().trim()); v.put("fecha",hoy());
          db.insert("ahorros",null,v);
          mostrar();
          long falta=Funciones21.faltante(metaAhorro(),apartadoMes());
          Toast.makeText(this,metaAhorro()>0&&falta==0?"🎉 Meta alcanzada":"Apartado 🐷",
            Toast.LENGTH_LONG).show();
        }catch(Exception e){ registrarError("apartar ahorro",e);
          Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show(); }
      }).setNegativeButton("Cancelar",null).show();
  }
  // ----- Recurrentes -----
  /** Registra los recurrentes vencidos y avanza su próxima fecha. */
  void generarRecurrentesVencidos(){
    try{
      Cursor c=db.rawQuery(
        "SELECT id,tipo,monto,categoria,nota,frecuencia,proxima FROM recurrentes WHERE activo=1",null);
      List<Object[]> filas=new ArrayList<>();
      while(c.moveToNext()) filas.add(new Object[]{c.getLong(0),c.getInt(1),c.getLong(2),
        c.getString(3),c.getString(4),c.getString(5),c.getString(6)});
      c.close();
      int generados=0;
      db.beginTransaction();
      try{
        for(Object[] r:filas){
          String proxima=(String)r[6]; int vueltas=0;
          while(Funciones21.vencido(proxima,hoy())&&vueltas<60){
            ContentValues v=new ContentValues();
            v.put("tipo",(int)r[1]); v.put("monto",(long)r[2]);
            v.put("categoria",(String)r[3]); v.put("nota",(String)r[4]);
            v.put("fecha",proxima);
            db.insert("movimientos",null,v);
            generados++; vueltas++;
            proxima=Funciones21.siguienteFecha(proxima,(String)r[5]);
          }
          if(vueltas>0){
            ContentValues u=new ContentValues(); u.put("proxima",proxima);
            db.update("recurrentes",u,"id=?",new String[]{""+r[0]});
          }
        }
        db.setTransactionSuccessful();
      } finally { db.endTransaction(); }
      if(generados>0) Toast.makeText(this,
        "🔁 "+generados+" movimiento(s) recurrente(s) registrados",Toast.LENGTH_LONG).show();
    }catch(Exception e){ registrarError("generar recurrentes",e); }
  }
  List<Object[]> leerRecurrentes(){
    List<Object[]> r=new ArrayList<>(); Cursor c=null;
    try{
      c=db.rawQuery("SELECT id,tipo,monto,categoria,nota,frecuencia,proxima,activo "
        +"FROM recurrentes ORDER BY activo DESC,proxima",null);
      while(c.moveToNext()) r.add(new Object[]{c.getLong(0),c.getInt(1),c.getLong(2),
        c.getString(3),c.getString(4),c.getString(5),c.getString(6),c.getInt(7)});
    }catch(Exception e){ registrarError("leer recurrentes",e); }
    finally{ if(c!=null) c.close(); }
    return r;
  }
  void dialogoRecurrente(Object[] rec){
    LinearLayout f=new LinearLayout(this); f.setOrientation(LinearLayout.VERTICAL);
    f.setPadding(dp(20),dp(10),dp(20),dp(4));
    Spinner tipo=new Spinner(this);
    tipo.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,
      new String[]{"⬇ Egreso","⬆ Ingreso"}));
    EditText monto=new EditText(this); monto.setHint("Monto"); monto.setInputType(8194);
    Spinner cat=new Spinner(this);
    EditText nota=new EditText(this); nota.setHint("Nota (opcional)");
    Spinner frecuencia=new Spinner(this);
    frecuencia.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,
      new String[]{"semanal","quincenal","mensual"}));
    EditText fecha=new EditText(this); fecha.setTag(hoy());
    fecha.setText(Calculos.fechaVisible(hoy())); fecha.setHint("Próxima fecha dd/mm/aa");
    fecha.setFocusable(false); fecha.setClickable(true);
    fecha.setOnClickListener(v->elegirFecha(fecha));
    int tipoInicial=rec!=null?(int)rec[1]:0;
    tipo.setSelection(tipoInicial);
    java.util.function.Consumer<Integer> aplicarCat=t->{
      String[] cats=categoriasDe(t);
      cat.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,cats));
      if(rec!=null&&(int)rec[1]==t){
        int idx=Arrays.asList(cats).indexOf((String)rec[3]);
        if(idx>=0) cat.setSelection(idx);
      }
    };
    aplicarCat.accept(tipoInicial);
    tipo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
      public void onItemSelected(AdapterView<?> p,View v,int pos,long id){ aplicarCat.accept(pos); }
      public void onNothingSelected(AdapterView<?> p){}
    });
    if(rec!=null){
      monto.setText(String.format(Locale.US,"%.2f",(long)rec[2]/100.0));
      nota.setText((String)rec[4]);
      frecuencia.setSelection(Arrays.asList("semanal","quincenal","mensual").indexOf((String)rec[5]));
      fecha.setTag((String)rec[6]); fecha.setText(Calculos.fechaVisible((String)rec[6]));
    }
    f.addView(tipo); f.addView(monto); f.addView(cat); f.addView(nota);
    f.addView(texto("Frecuencia",14,GRIS,false)); f.addView(frecuencia);
    f.addView(texto("Próxima vez",14,GRIS,false)); f.addView(fecha);
    ScrollView sc=new ScrollView(this); sc.addView(f);
    AlertDialog.Builder d=new AlertDialog.Builder(this)
      .setTitle(rec==null?"🔁 Nuevo recurrente":"🔁 Editar recurrente").setView(sc)
      .setPositiveButton("Guardar",(x,w)->{
        try{
          long cent=Calculos.parsearMonto(monto.getText().toString());
          String fechaIso=fecha.getTag() instanceof String?(String)fecha.getTag():"";
          if(!fechaIsoValida(fechaIso)) throw new IllegalArgumentException("Fecha inválida");
          ContentValues v=new ContentValues();
          v.put("tipo",tipo.getSelectedItemPosition()); v.put("monto",cent);
          v.put("categoria",(String)cat.getSelectedItem());
          v.put("nota",nota.getText().toString().trim());
          v.put("frecuencia",(String)frecuencia.getSelectedItem());
          v.put("proxima",fechaIso); v.put("activo",1);
          if(rec==null) db.insert("recurrentes",null,v);
          else db.update("recurrentes",v,"id=?",new String[]{""+rec[0]});
          generarRecurrentesVencidos(); mostrar();
          Toast.makeText(this,"Recurrente guardado 🔁",Toast.LENGTH_SHORT).show();
        }catch(Exception e){ registrarError("guardar recurrente",e);
          Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show(); }
      }).setNegativeButton("Cancelar",null);
    if(rec!=null) d.setNeutralButton("Borrar",(x,w)->{
      db.delete("recurrentes","id=?",new String[]{""+rec[0]}); mostrar(); });
    d.show();
  }
  // ----- CSV importar / restaurar -----
  void elegirCsv(int modo){
    modoImportacion=modo;
    Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType("*/*");
    i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"text/csv","text/plain","text/comma-separated-values"});
    omitirBloqueo=true;
    try{ startActivityForResult(i,REQ_IMPORTAR_CSV); }
    catch(Exception e){ registrarError("abrir selector CSV",e);
      Toast.makeText(this,"No se pudo abrir el selector de archivos",Toast.LENGTH_LONG).show(); }
  }
  protected void onActivityResult(int req,int res,Intent data){
    super.onActivityResult(req,res,data);
    if(req==REQ_GOOGLE){
      String correo=data==null?null:data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
      if(res==RESULT_OK&&PerfilGoogle.correoValido(correo)) obtenerPerfilGoogle(correo,false);
      else Toast.makeText(this,"Inicio de sesión con Google cancelado",Toast.LENGTH_SHORT).show();
      return;
    }
    if(req==REQ_GOOGLE_AUTH){
      String correo=correoGooglePendiente; correoGooglePendiente=null;
      if(res==RESULT_OK&&PerfilGoogle.correoValido(correo)) obtenerPerfilGoogle(correo,true);
      else Toast.makeText(this,"Autorización de Google cancelada",Toast.LENGTH_SHORT).show();
      return;
    }
    if(res!=RESULT_OK||data==null||data.getData()==null) return;
    if(req==REQ_IMPORTAR_CSV) importarCsv(data.getData());
    else if(req==REQ_PDF_MES) escribirPdfMes(data.getData());
  }
  void importarCsv(Uri uri){
    new Thread(()->{
      String textoCsv=null; String error=null;
      try(InputStream in=getContentResolver().openInputStream(uri)){
        textoCsv=leerTodo(in);
      }catch(Exception e){ registrarError("leer CSV importado",e); error=e.getMessage(); }
      final String textoF=textoCsv,errorF=error;
      runOnUiThread(()->{
        if(errorF!=null||textoF==null){ dialogo("Importar CSV","No se pudo leer el archivo."); return; }
        Funciones21.ResultadoCsv r=Funciones21.parsearCsv(textoF);
        if(r.filas.isEmpty()){
          dialogo("Importar CSV","Sin movimientos válidos.\n"
            +String.join("\n",r.errores));
          return;
        }
        String resumen="Movimientos válidos: "+r.filas.size()
          +(r.errores.isEmpty()?"":"\nErrores (se omiten):\n"+String.join("\n",r.errores))
          +(modoImportacion==1
            ?"\n\n⚠️ RESTAURAR reemplaza TODOS tus movimientos actuales por los del archivo."
            :"\n\nSe agregan sin duplicar los que ya existan iguales.");
        new AlertDialog.Builder(this)
          .setTitle(modoImportacion==1?"Restaurar CSV":"Importar CSV")
          .setMessage(resumen)
          .setPositiveButton(modoImportacion==1?"Sí, restaurar":"Importar",
            (x,w)->aplicarImportacion(r))
          .setNegativeButton("Cancelar",null).show();
      });
    }).start();
  }
  void aplicarImportacion(Funciones21.ResultadoCsv r){
    try{
      Set<String> existentes=new HashSet<>();
      if(modoImportacion==0)
        for(Object[] m:leer("",null))
          existentes.add(m[5]+"|"+m[1]+"|"+m[2]+"|"+m[3]+"|"+m[4]);
      int agregados=0,omitidos=0;
      db.beginTransaction();
      try{
        if(modoImportacion==1) db.delete("movimientos",null,null);
        for(Funciones21.FilaCsv fila:r.filas){
          if(modoImportacion==0&&existentes.contains(fila.clave())){ omitidos++; continue; }
          if(!categoriaValida21(fila.tipo,fila.categoria)){
            ContentValues cv=new ContentValues();
            cv.put("nombre",fila.categoria); cv.put("tipo",fila.tipo);
            cv.put("icono","📌"); cv.put("color",0xFFF2C94C);
            db.insertWithOnConflict("categorias_personalizadas",null,cv,
              SQLiteDatabase.CONFLICT_IGNORE);
          }
          ContentValues v=new ContentValues();
          v.put("tipo",fila.tipo); v.put("monto",fila.monto);
          v.put("categoria",fila.categoria); v.put("nota",fila.nota);
          v.put("fecha",fila.fecha);
          db.insert("movimientos",null,v);
          existentes.add(fila.clave()); agregados++;
        }
        db.setTransactionSuccessful();
      } finally { db.endTransaction(); }
      cargarCategoriasPersonalizadas(); mostrar();
      dialogo(modoImportacion==1?"Restaurado ✅":"Importado ✅",
        "Agregados: "+agregados+(omitidos>0?"\nDuplicados omitidos: "+omitidos:"")
        +(r.errores.isEmpty()?"":"\nCon error (omitidos): "+r.errores.size()));
    }catch(Exception e){ registrarError("aplicar importación CSV",e);
      dialogo("Importar CSV","No se pudo importar: "+e.getMessage()); }
  }
  // ----- PDF resumen mensual -----
  void guardarPdfMes(){
    Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType("application/pdf");
    i.putExtra(Intent.EXTRA_TITLE,"resumen-"+hoy().substring(0,7)+".pdf");
    omitirBloqueo=true;
    try{ startActivityForResult(i,REQ_PDF_MES); }
    catch(Exception e){ registrarError("crear PDF",e);
      Toast.makeText(this,"No se pudo crear el PDF",Toast.LENGTH_LONG).show(); }
  }
  List<String> lineasResumenMes(){
    String mes=hoy().substring(0,7);
    List<Object[]> ms=leer("WHERE substr(fecha,1,7)=?",new String[]{mes});
    long[] t=totales(ms);
    List<String> lineas=new ArrayList<>();
    lineas.add("GASTOS DIARIOS · Resumen de "+Funciones21.nombreMes(mes));
    lineas.add("Generado el "+Calculos.fechaVisible(hoy())+" · v"+VERSION);
    lineas.add("");
    lineas.add("Ingresos:  "+Calculos.dinero(t[0]));
    lineas.add("Egresos:   "+Calculos.dinero(t[1]));
    lineas.add("Balance:   "+Calculos.dinero(t[2]));
    if(metaAhorro()>0){
      lineas.add("Meta de ahorro: "+Calculos.dinero(metaAhorro())
        +" · Apartado: "+Calculos.dinero(apartadoMes())
        +" ("+Funciones21.progresoAhorro(metaAhorro(),apartadoMes())+"%)"
        +" · Faltan: "+Calculos.dinero(Funciones21.faltante(metaAhorro(),apartadoMes())));
    }
    Map<String,Long> pres=presupuestos();
    if(!pres.isEmpty()){
      lineas.add(""); lineas.add("PRESUPUESTOS");
      for(Map.Entry<String,Long> e:pres.entrySet()){
        long usado=sumaMes(0,e.getKey());
        lineas.add(e.getKey()+": "+Calculos.dinero(usado)+" / "
          +Calculos.dinero(e.getValue())+" ("+Funciones21.porcentaje(usado,e.getValue())+"%)");
      }
    }
    for(int tipo=1;tipo>=0;tipo--){
      Map<String,Long> por=new TreeMap<>();
      for(Object[] m:ms) if((int)m[1]==tipo){
        String cat=esPersonalizada(tipo,(String)m[3])?(String)m[3]
          :Calculos.categoriaMigrada(tipo,(String)m[3]);
        por.put(cat,por.getOrDefault(cat,0L)+(long)m[2]);
      }
      if(por.isEmpty()) continue;
      lineas.add(""); lineas.add(tipo==1?"INGRESOS POR CATEGORÍA":"EGRESOS POR CATEGORÍA");
      for(Map.Entry<String,Long> e:por.entrySet())
        lineas.add(e.getKey()+": "+Calculos.dinero(e.getValue()));
    }
    lineas.add(""); lineas.add("MOVIMIENTOS ("+ms.size()+")");
    List<Object[]> ordenados=new ArrayList<>(ms);
    Collections.reverse(ordenados);
    for(Object[] m:ordenados)
      lineas.add(Calculos.fechaVisible((String)m[5])+"  "
        +((int)m[1]==1?"+":"-")+Calculos.dinero((long)m[2])+"  "+m[3]
        +(((String)m[4]).isEmpty()?"":" · "+m[4]));
    return lineas;
  }
  void escribirPdfMes(Uri uri){
    try{
      List<String> lineas=lineasResumenMes();
      PdfDocument doc=new PdfDocument();
      Paint titulo=new Paint(Paint.ANTI_ALIAS_FLAG);
      titulo.setTextSize(20); titulo.setTypeface(Typeface.DEFAULT_BOLD); titulo.setColor(AZUL);
      Paint cuerpo=new Paint(Paint.ANTI_ALIAS_FLAG);
      cuerpo.setTextSize(12); cuerpo.setColor(0xFF111827);
      int porPagina=42, pagina=1;
      for(int desde=0;desde<lineas.size()||desde==0;desde+=porPagina){
        PdfDocument.PageInfo info=new PdfDocument.PageInfo.Builder(595,842,pagina++).create();
        PdfDocument.Page page=doc.startPage(info);
        Canvas cv=page.getCanvas();
        float y=56;
        for(int i=desde;i<Math.min(lineas.size(),desde+porPagina);i++){
          String linea=lineas.get(i);
          boolean esTitulo=i==0;
          boolean esSeccion=linea.equals(linea.toUpperCase(Locale.ROOT))
            &&linea.length()>3&&!linea.startsWith("GASTOS");
          Paint p=esTitulo?titulo:cuerpo;
          if(esSeccion) p.setTypeface(Typeface.DEFAULT_BOLD); else if(!esTitulo) p.setTypeface(Typeface.DEFAULT);
          String visible=linea.length()>92?linea.substring(0,92)+"…":linea;
          cv.drawText(visible,44,y,p);
          y+=esTitulo?30:17;
        }
        doc.finishPage(page);
        if(desde+porPagina>=lineas.size()) break;
      }
      try(OutputStream out=getContentResolver().openOutputStream(uri)){
        doc.writeTo(out);
      }
      doc.close();
      Toast.makeText(this,"PDF guardado 📄",Toast.LENGTH_LONG).show();
    }catch(Exception e){ registrarError("escribir PDF mensual",e);
      dialogo("Resumen PDF","No se pudo guardar el PDF: "+e.getMessage()); }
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
    LinearLayout cuenta=tarjetaDesplegable("cuenta_google","👤 Cuenta Google",true);
    LinearLayout filaPerfil=new LinearLayout(this); filaPerfil.setGravity(Gravity.CENTER_VERTICAL);
    filaPerfil.addView(vistaFotoPerfil(dp(56)),new LinearLayout.LayoutParams(dp(56),dp(56)));
    LinearLayout colPerfil=new LinearLayout(this); colPerfil.setOrientation(LinearLayout.VERTICAL);
    colPerfil.setPadding(dp(12),0,0,0);
    colPerfil.addView(texto(googleConectado()?nombreGoogle():"Sin sesión de Google",17,TEXTO,true));
    colPerfil.addView(texto(googleConectado()?correoGoogle()
      :"Inicia sesión para ver tu nombre y foto al principio de la app.",13,GRIS,false));
    filaPerfil.addView(colPerfil,new LinearLayout.LayoutParams(0,-2,1));
    cuenta.addView(filaPerfil);
    Button btnGoogle=boton(googleConectado()?"Cambiar cuenta de Google":"Iniciar sesión con Google",AZUL);
    btnGoogle.setOnClickListener(v->iniciarSesionGoogle()); cuenta.addView(btnGoogle);
    if(googleConectado()){
      Button btnSalirGoogle=boton("Cerrar sesión de Google",ROJO);
      btnSalirGoogle.setOnClickListener(v->cerrarSesionGoogle()); cuenta.addView(btnSalirGoogle);
    }
    cuenta.addView(texto("Solo nombre y foto para mostrar, guardados en este teléfono. Tus movimientos siguen locales en SQLite, no se suben, y la app funciona offline con el perfil guardado.",13,GRIS,false));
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

    // ----- v2.1 en Configuración -----
    LinearLayout ahorroCard=tarjetaDesplegable("ahorro","🐷 Ahorro",false);
    ahorroCard.addView(texto(metaAhorro()>0
      ?"Meta mensual: "+Calculos.dinero(metaAhorro())+" · Apartado este mes: "
        +Calculos.dinero(apartadoMes())+" · Faltan "
        +Calculos.dinero(Funciones21.faltante(metaAhorro(),apartadoMes()))
      :"Sin meta todavía. Pon una meta mensual y aparta desde tus ingresos.",14,GRIS,false));
    Button btnMeta=boton(metaAhorro()>0?"Cambiar meta de ahorro":"Poner meta de ahorro",AZUL);
    btnMeta.setOnClickListener(v->dialogoMetaAhorro()); ahorroCard.addView(btnMeta);
    Button btnApartar=boton("Apartar ahora",VERDE);
    btnApartar.setOnClickListener(v->dialogoApartar()); ahorroCard.addView(btnApartar);

    LinearLayout presCard=tarjetaDesplegable("presupuestos","🎯 Presupuestos por categoría",false);
    presCard.addView(texto("Límite mensual por categoría de egreso. Alerta al 80% y al 100%. Toca una categoría para poner o quitar su límite.",14,GRIS,false));
    Map<String,Long> presActuales=presupuestos();
    for(String catPres:categoriasDe(0)){
      Long limite=presActuales.get(catPres);
      long usado=sumaMes(0,catPres);
      Button filaPres=boton(icono(catPres)+" "+catPres+(limite==null
        ?" · sin límite"
        :" · "+Calculos.dinero(usado)+" / "+Calculos.dinero(limite)
          +" ("+Funciones21.porcentaje(usado,limite)+"%)"),SUPERFICIE);
      filaPres.setTextColor(TEXTO); filaPres.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
      filaPres.setOnClickListener(v->dialogoPresupuesto(catPres));
      LinearLayout.LayoutParams plp=new LinearLayout.LayoutParams(-1,dp(48));
      plp.setMargins(0,dp(3),0,dp(3)); presCard.addView(filaPres,plp);
    }

    LinearLayout recCard=tarjetaDesplegable("recurrentes","🔁 Recurrentes",false);
    recCard.addView(texto("Ingresos o egresos que se repiten: se registran solos al vencer (al abrir la app).",14,GRIS,false));
    List<Object[]> recs=leerRecurrentes();
    if(recs.isEmpty()) recCard.addView(texto("Sin recurrentes todavía.",14,GRIS,false));
    for(Object[] rec:recs){
      Button filaRec=boton(((int)rec[1]==1?"⬆ ":"⬇ ")+icono((String)rec[3])+" "+rec[3]
        +" · "+Calculos.dinero((long)rec[2])+" · "+rec[5]
        +" · próxima "+Calculos.fechaVisible((String)rec[6]),SUPERFICIE);
      filaRec.setTextColor(TEXTO); filaRec.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
      filaRec.setOnClickListener(v->dialogoRecurrente(rec));
      LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(-1,dp(52));
      rlp.setMargins(0,dp(3),0,dp(3)); recCard.addView(filaRec,rlp);
    }
    Button btnRec=boton("＋ Nuevo recurrente",VERDE);
    btnRec.setOnClickListener(v->dialogoRecurrente(null)); recCard.addView(btnRec);

    LinearLayout catCard=tarjetaDesplegable("categorias","🏷️ Categorías personalizadas",false);
    catCard.addView(texto("Crea tus propias categorías de ingreso o egreso, con icono y color. Aparecen al registrar.",14,GRIS,false));
    Cursor cc=db.rawQuery("SELECT nombre,tipo FROM categorias_personalizadas ORDER BY tipo,nombre",null);
    List<Object[]> personales=new ArrayList<>();
    while(cc.moveToNext()) personales.add(new Object[]{cc.getString(0),cc.getInt(1)});
    cc.close();
    if(personales.isEmpty()) catCard.addView(texto("Sin categorías personalizadas todavía.",14,GRIS,false));
    for(Object[] perCat:personales){
      LinearLayout filaPer=new LinearLayout(this); filaPer.setGravity(Gravity.CENTER_VERTICAL);
      filaPer.addView(texto(icono((String)perCat[0])+" "+perCat[0]
        +" · "+((int)perCat[1]==1?"ingreso":"egreso"),15,TEXTO,false),
        new LinearLayout.LayoutParams(0,-2,1));
      Button borrarPer=boton("Borrar",ROJO);
      borrarPer.setOnClickListener(v->borrarCategoriaPersonalizada((String)perCat[0],(int)perCat[1]));
      filaPer.addView(borrarPer,new LinearLayout.LayoutParams(dp(96),dp(44)));
      catCard.addView(filaPer);
    }
    Button btnCat=boton("＋ Nueva categoría",ACENTO);
    btnCat.setOnClickListener(v->dialogoCategoriaPersonalizada()); catCard.addView(btnCat);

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
    Button btnImportar=boton("Importar CSV (agregar sin duplicar)",VERDE);
    btnImportar.setOnClickListener(v->elegirCsv(0)); datos.addView(btnImportar);
    Button btnRestaurar=boton("Restaurar CSV (reemplaza todo)",ROJO);
    btnRestaurar.setOnClickListener(v->elegirCsv(1)); datos.addView(btnRestaurar);
    datos.addView(texto("Formato: fecha,tipo,categoria,nota,monto (el mismo que exporta la app). Restaurar pide confirmación y reemplaza todos los movimientos.",13,GRIS,false));
    Button btnPdfDatos=boton("📄 Guardar resumen mensual en PDF",ACENTO);
    btnPdfDatos.setOnClickListener(v->guardarPdfMes()); datos.addView(btnPdfDatos);
    contenido.addView(texto("Gastos Diarios v"+VERSION,13,GRIS,false));
  }
  void dialogoPresupuesto(String categoria){
    EditText monto=new EditText(this);
    monto.setHint("Límite mensual, ej. 2000"); monto.setInputType(8194);
    Long actual=presupuestos().get(categoria);
    if(actual!=null) monto.setText(String.format(Locale.US,"%.2f",actual/100.0));
    new AlertDialog.Builder(this).setTitle("🎯 Presupuesto · "+categoria).setView(monto)
      .setPositiveButton("Guardar",(x,w)->{
        try{
          long cent=Calculos.parsearMonto(monto.getText().toString());
          ContentValues v=new ContentValues();
          v.put("categoria",categoria); v.put("limite",cent);
          db.insertWithOnConflict("presupuestos",null,v,SQLiteDatabase.CONFLICT_REPLACE);
          mostrar(); Toast.makeText(this,"Presupuesto guardado 🎯",Toast.LENGTH_SHORT).show();
        }catch(Exception e){ Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show(); }
      })
      .setNeutralButton("Quitar límite",(x,w)->{
        db.delete("presupuestos","categoria=?",new String[]{categoria}); mostrar(); })
      .setNegativeButton("Cancelar",null).show();
  }
  void dialogoCategoriaPersonalizada(){
    LinearLayout f=new LinearLayout(this); f.setOrientation(LinearLayout.VERTICAL);
    f.setPadding(dp(20),dp(10),dp(20),dp(4));
    EditText nombre=new EditText(this); nombre.setHint("Nombre, ej. Mascotas");
    Spinner tipo=new Spinner(this);
    tipo.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,
      new String[]{"⬇ Egreso","⬆ Ingreso"}));
    String[] iconos={"📌","🐶","🎁","✈️","🎮","👕","💡","📱","🎵","⚽","🍕","🚕"};
    Spinner iconoSel=new Spinner(this);
    iconoSel.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,iconos));
    String[] nombresColor={"Azul","Verde","Rojo","Naranja","Morado","Turquesa","Rosa","Dorado"};
    int[] valoresColor={0xFF2E6BC4,0xFF1E9E6A,0xFFE05252,0xFFF2994A,0xFF9B51E0,0xFF00A8A8,0xFFEB5757,0xFFD9A404};
    Spinner colorSel=new Spinner(this);
    colorSel.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,nombresColor));
    f.addView(nombre); f.addView(tipo);
    f.addView(texto("Icono",14,GRIS,false)); f.addView(iconoSel);
    f.addView(texto("Color",14,GRIS,false)); f.addView(colorSel);
    new AlertDialog.Builder(this).setTitle("🏷️ Nueva categoría").setView(f)
      .setPositiveButton("Crear",(x,w)->{
        try{
          String n=Funciones21.nombreCategoriaValido(nombre.getText().toString());
          int t=tipo.getSelectedItemPosition();
          if(categoriaValida21(t,n))
            throw new IllegalArgumentException("Esa categoría ya existe para ese tipo");
          ContentValues v=new ContentValues();
          v.put("nombre",n); v.put("tipo",t);
          v.put("icono",iconos[iconoSel.getSelectedItemPosition()]);
          v.put("color",valoresColor[colorSel.getSelectedItemPosition()]);
          db.insert("categorias_personalizadas",null,v);
          cargarCategoriasPersonalizadas(); mostrar();
          Toast.makeText(this,"Categoría creada 🏷️",Toast.LENGTH_SHORT).show();
        }catch(Exception e){ registrarError("crear categoría",e);
          Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show(); }
      }).setNegativeButton("Cancelar",null).show();
  }
  void borrarCategoriaPersonalizada(String nombre,int tipo){
    Cursor c=db.rawQuery("SELECT COUNT(*) FROM movimientos WHERE categoria=? AND tipo=?",
      new String[]{nombre,""+tipo});
    long usados=c.moveToFirst()?c.getLong(0):0; c.close();
    if(usados>0){
      dialogo("Categoría en uso","«"+nombre+"» tiene "+usados
        +" movimiento(s). Edítalos a otra categoría antes de borrarla.");
      return;
    }
    db.delete("categorias_personalizadas","nombre=? AND tipo=?",new String[]{nombre,""+tipo});
    db.delete("presupuestos","categoria=?",new String[]{nombre});
    cargarCategoriasPersonalizadas(); mostrar();
    Toast.makeText(this,"Categoría borrada",Toast.LENGTH_SHORT).show();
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
