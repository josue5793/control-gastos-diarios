package com.josue.gastos;
import java.util.*;

/** Lógica pura v2.1: presupuestos, ahorro, recurrentes, CSV y filtros. */
public class Funciones21 {
  // ---------- Presupuestos y ahorro ----------
  /** Porcentaje usado 0..999 (puede pasar de 100). Sin límite => 0. */
  public static int porcentaje(long usado,long limite){
    if(limite<=0) return 0;
    long p=usado*100/limite;
    if(p<0) return 0;
    return (int)Math.min(999,p);
  }
  /** 0 sin alerta, 1 cerca (>=80%), 2 alcanzado/excedido (>=100%). */
  public static int nivelAlerta(long usado,long limite){
    if(limite<=0) return 0;
    if(usado>=limite) return 2;
    if(usado*100>=limite*80) return 1;
    return 0;
  }
  public static long faltante(long meta,long apartado){
    return Math.max(0,meta-apartado);
  }
  public static int progresoAhorro(long meta,long apartado){
    return Math.min(100,porcentaje(apartado,meta));
  }

  // ---------- Recurrentes ----------
  public static boolean frecuenciaValida(String f){
    return "semanal".equals(f)||"quincenal".equals(f)||"mensual".equals(f);
  }
  /** Siguiente fecha ISO tras una ocurrencia. Mensual respeta fin de mes. */
  public static String siguienteFecha(String iso,String frecuencia){
    if(!Calculos.fechaIsoValida(iso)) throw new IllegalArgumentException("Fecha inválida");
    if(!frecuenciaValida(frecuencia)) throw new IllegalArgumentException("Frecuencia inválida");
    int anio=Integer.parseInt(iso.substring(0,4));
    int mes=Integer.parseInt(iso.substring(5,7));
    int dia=Integer.parseInt(iso.substring(8,10));
    if("mensual".equals(frecuencia)){
      mes++; if(mes>12){mes=1;anio++;}
      int max=diasMes(anio,mes);
      return String.format(Locale.US,"%04d-%02d-%02d",anio,mes,Math.min(dia,max));
    }
    int sumar="semanal".equals(frecuencia)?7:15;
    // Suma de días con aritmética de calendario pura (sin java.time en tests viejos no importa, pero simple).
    while(sumar>0){
      int max=diasMes(anio,mes);
      int avance=Math.min(sumar,max-dia);
      dia+=avance; sumar-=avance;
      if(sumar>0){ dia=1; sumar--; mes++; if(mes>12){mes=1;anio++;} }
    }
    return String.format(Locale.US,"%04d-%02d-%02d",anio,mes,dia);
  }
  static int diasMes(int anio,int mes){
    int[] d={31,Calculos.esBisiesto(anio)?29:28,31,30,31,30,31,31,30,31,30,31};
    return d[mes-1];
  }
  /** ¿La próxima ocurrencia ya venció (<= hoy)? Comparación ISO lexicográfica. */
  public static boolean vencido(String proxima,String hoy){
    return Calculos.fechaIsoValida(proxima)&&Calculos.fechaIsoValida(hoy)
      &&proxima.compareTo(hoy)<=0;
  }

  // ---------- Categorías personalizadas ----------
  public static String nombreCategoriaValido(String nombre){
    if(nombre==null) throw new IllegalArgumentException("Escribe el nombre de la categoría");
    String n=nombre.trim().replaceAll("\\s+"," ");
    if(n.length()<2||n.length()>24)
      throw new IllegalArgumentException("La categoría debe tener de 2 a 24 caracteres");
    if(n.contains(",")||n.contains("\"")||n.contains("\n"))
      throw new IllegalArgumentException("La categoría no puede llevar comas ni comillas");
    return n;
  }
  public static boolean esCategoriaBase(int tipo,String nombre){
    return Calculos.categoriaValida(tipo,nombre);
  }

  // ---------- Filtro de historial ----------
  /** tipoFiltro: -1 todos, 0 egresos, 1 ingresos. categoria null/"" = todas. */
  public static boolean coincideFiltro(int tipo,String categoria,String nota,String fecha,
                                       String texto,int tipoFiltro,String categoriaFiltro){
    if(tipoFiltro>=0&&tipo!=tipoFiltro) return false;
    if(categoriaFiltro!=null&&!categoriaFiltro.isEmpty()&&!categoriaFiltro.equals(categoria))
      return false;
    if(texto==null||texto.trim().isEmpty()) return true;
    String q=texto.trim().toLowerCase(Locale.ROOT);
    String todo=((categoria==null?"":categoria)+" "+(nota==null?"":nota)+" "
      +(fecha==null?"":fecha)+" "+Calculos.fechaVisible(fecha==null?"":fecha))
      .toLowerCase(Locale.ROOT);
    return todo.contains(q);
  }

  // ---------- CSV importar/restaurar ----------
  public static class FilaCsv{
    public String fecha,categoria,nota; public int tipo; public long monto;
    FilaCsv(String f,int t,String c,String n,long m){fecha=f;tipo=t;categoria=c;nota=n;monto=m;}
    public String clave(){ return fecha+"|"+tipo+"|"+monto+"|"+categoria+"|"+nota; }
  }
  public static class ResultadoCsv{
    public List<FilaCsv> filas=new ArrayList<>();
    public List<String> errores=new ArrayList<>();
  }
  /** Parsea el CSV que exporta la app: fecha,tipo,categoria,nota,monto.
      Acepta encabezado opcional, comillas, fecha dd/mm/aa y tipo 0/1. */
  public static ResultadoCsv parsearCsv(String texto){
    ResultadoCsv r=new ResultadoCsv();
    if(texto==null||texto.trim().isEmpty()){ r.errores.add("El archivo está vacío"); return r; }
    List<List<String>> registros=registrosCsv(texto);
    int linea=0;
    for(List<String> cols:registros){
      linea++;
      if(cols.size()==1&&cols.get(0).trim().isEmpty()) continue;
      if(linea==1&&cols.size()>=2&&cols.get(0).trim().equalsIgnoreCase("fecha")
          &&cols.get(1).trim().equalsIgnoreCase("tipo")) continue;
      try{
        if(cols.size()<5) throw new IllegalArgumentException("faltan columnas (fecha,tipo,categoria,nota,monto)");
        String fechaCruda=cols.get(0).trim();
        String fecha=Calculos.fechaIsoValida(fechaCruda)?fechaCruda
          :Calculos.fechaIsoDesdeVisible(fechaCruda);
        String tipoCrudo=cols.get(1).trim().toLowerCase(Locale.ROOT);
        int tipo;
        if(tipoCrudo.equals("ingreso")||tipoCrudo.equals("1")) tipo=1;
        else if(tipoCrudo.equals("egreso")||tipoCrudo.equals("0")) tipo=0;
        else throw new IllegalArgumentException("tipo debe ser ingreso o egreso");
        String categoria=nombreCategoriaValido(cols.get(2));
        // Nota puede traer comas si venía sin comillas: se unen columnas extra.
        String nota=cols.get(3).trim();
        String montoCrudo=cols.get(cols.size()-1).trim();
        if(cols.size()>5){
          StringBuilder sb=new StringBuilder(nota);
          for(int i=4;i<cols.size()-1;i++) sb.append(", ").append(cols.get(i).trim());
          nota=sb.toString();
        }
        long monto=Calculos.parsearMonto(montoCrudo);
        r.filas.add(new FilaCsv(fecha,tipo,categoria,nota,monto));
      }catch(Exception e){
        r.errores.add("Línea "+linea+": "+e.getMessage());
        if(r.errores.size()>=10) break;
      }
    }
    if(r.filas.isEmpty()&&r.errores.isEmpty()) r.errores.add("No se encontraron movimientos");
    return r;
  }
  /** Divide CSV respetando comillas dobles y saltos dentro de comillas. */
  static List<List<String>> registrosCsv(String texto){
    List<List<String>> registros=new ArrayList<>();
    List<String> cols=new ArrayList<>();
    StringBuilder campo=new StringBuilder();
    boolean enComillas=false;
    String t=texto.replace("\r\n","\n").replace('\r','\n');
    for(int i=0;i<t.length();i++){
      char c=t.charAt(i);
      if(enComillas){
        if(c=='"'){
          if(i+1<t.length()&&t.charAt(i+1)=='"'){ campo.append('"'); i++; }
          else enComillas=false;
        } else campo.append(c);
      } else if(c=='"'&&campo.length()==0){
        enComillas=true;
      } else if(c==','){
        cols.add(campo.toString()); campo.setLength(0);
      } else if(c=='\n'){
        cols.add(campo.toString()); campo.setLength(0);
        registros.add(cols); cols=new ArrayList<>();
      } else campo.append(c);
    }
    if(campo.length()>0||!cols.isEmpty()){
      cols.add(campo.toString()); registros.add(cols);
    }
    return registros;
  }

  // ---------- Resumen mensual (texto base del PDF) ----------
  public static String nombreMes(String anioMes){
    String[] meses={"enero","febrero","marzo","abril","mayo","junio","julio",
      "agosto","septiembre","octubre","noviembre","diciembre"};
    try{
      int mes=Integer.parseInt(anioMes.substring(5,7));
      return meses[mes-1]+" "+anioMes.substring(0,4);
    }catch(Exception e){ return anioMes==null?"":anioMes; }
  }
}
