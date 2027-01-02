package com.josue.gastos;
import java.util.*;
public class Calculos {
  // Categorías separadas por tipo (v1.8): ingresos con las suyas propias.
  public static final String[] CATEGORIAS_EGRESO=
    {"Comida","Transporte","Casa","Salud","Escuela","Trabajo","Otro"};
  public static final String[] CATEGORIAS_INGRESO=
    {"Sueldo","Ventas","Honorarios","Beca","Reembolso","Intereses","Renta","Capital inicial","Otro ingreso"};
  public static String[] categoriasDe(int tipo){ return tipo==1?CATEGORIAS_INGRESO:CATEGORIAS_EGRESO; }
  public static boolean categoriaValida(int tipo,String cat){
    if(cat==null) return false;
    for(String c:categoriasDe(tipo)) if(c.equals(cat)) return true;
    return false;
  }
  /**
   * Migración v1.8 de datos existentes: cada movimiento queda en una
   * categoría válida para su tipo. Sueldo/Ventas ya eran de ingreso y se
   * conservan; Trabajo (ingreso) pasa a Honorarios; Otro (ingreso) a
   * Otro ingreso; cualquier categoría del otro tipo o desconocida cae en
   * Otro / Otro ingreso. Idempotente: aplicarla dos veces no cambia nada.
   */
  public static String categoriaMigrada(int tipo,String cat){
    if(categoriaValida(tipo,cat)) return cat;
    if(tipo==1){
      if("Trabajo".equals(cat)) return "Honorarios";
      return "Otro ingreso";
    }
    return "Otro";
  }
  /** Si la migración cambia la categoría, conserva la original en la nota. */
  public static String notaTrasMigracion(String nota,String catOriginal,String catNueva){
    String n=nota==null?"":nota.trim();
    if(catOriginal==null||catOriginal.isEmpty()||catOriginal.equals(catNueva)) return n;
    String marca="Antes: "+catOriginal;
    if(n.contains(marca)) return n;
    return n.isEmpty()?marca:n+" · "+marca;
  }
  public static long balance(List<long[]> movs){ long b=0; for(long[] m:movs) b+= m[0]==1? m[1] : -m[1]; return b; }

  /** Formatea centavos como $1,234.50 / -$1,234.50 (separador de miles). */
  public static String dinero(long centavos){
    long a=Math.abs(centavos);
    String entero=Long.toString(a/100);
    StringBuilder sb=new StringBuilder();
    if(centavos<0) sb.append('-');
    sb.append('$');
    for(int i=0;i<entero.length();i++){
      if(i>0 && (entero.length()-i)%3==0) sb.append(',');
      sb.append(entero.charAt(i));
    }
    sb.append('.').append(String.format("%02d",a%100));
    return sb.toString();
  }

  /**
   * Parsea un monto a centavos (long), sin usar double.
   * Acepta: "150", "150.50", "150,50" (coma decimal), "1,500" y "$1,234.50"
   * (coma de miles), "1.500,50" (punto de miles + coma decimal).
   * Rechaza formatos ambiguos o inválidos en vez de adivinar:
   * p. ej. "150,500" se lee como miles (150500), nunca como 150.50;
   * "1,23,456", "150.500", "1.2.3" y textos no numéricos lanzan excepción.
   */
  public static long parsearMonto(String s){
    if(s==null) throw new IllegalArgumentException("monto vacío");
    s=s.trim().replace(" ","");
    if(s.startsWith("$")) s=s.substring(1);
    if(s.startsWith("+")) s=s.substring(1);
    if(s.isEmpty()) throw new IllegalArgumentException("monto vacío");
    if(s.startsWith("-")) throw new IllegalArgumentException("monto debe ser mayor a cero");
    for(char c:s.toCharArray())
      if(!Character.isDigit(c)&&c!=','&&c!='.')
        throw new IllegalArgumentException("monto inválido: usa solo dígitos, coma o punto");

    String entero, decimales="";
    int coma=s.lastIndexOf(','), punto=s.lastIndexOf('.');
    if(coma>=0 && punto>=0){
      // El último separador es el decimal; el otro debe agrupar miles.
      int dec=Math.max(coma,punto);
      char miles=s.charAt(dec)==','?'.':',';
      entero=quitarMiles(s.substring(0,dec),miles);
      decimales=s.substring(dec+1);
    } else if(coma>=0){
      int despues=s.length()-coma-1;
      if(despues==3 && s.indexOf(',')==coma){
        entero=quitarMiles(s,',');            // "1,500" = mil quinientos
      } else if(despues>=1 && despues<=2 && s.indexOf(',')==coma){
        entero=s.substring(0,coma); decimales=s.substring(coma+1); // "150,50"
      } else if(s.indexOf(',')!=coma){
        entero=quitarMiles(s,',');            // "1,234,567"
      } else throw new IllegalArgumentException("monto ambiguo: revisa la coma");
    } else if(punto>=0){
      if(s.indexOf('.')!=punto) throw new IllegalArgumentException("monto ambiguo: revisa el punto");
      entero=s.substring(0,punto); decimales=s.substring(punto+1);
    } else entero=s;

    if(entero.isEmpty()||!entero.chars().allMatch(Character::isDigit))
      throw new IllegalArgumentException("monto inválido");
    if(decimales.length()>2||!decimales.chars().allMatch(Character::isDigit))
      throw new IllegalArgumentException("monto inválido: máximo 2 decimales");
    long pesos;
    try{ pesos=Long.parseLong(entero); }
    catch(NumberFormatException e){ throw new IllegalArgumentException("monto demasiado grande"); }
    long cent=decimales.isEmpty()?0:Long.parseLong((decimales+"00").substring(0,2));
    long total;
    try{ total=Math.addExact(Math.multiplyExact(pesos,100L),cent); }
    catch(ArithmeticException e){ throw new IllegalArgumentException("monto demasiado grande"); }
    if(total<=0) throw new IllegalArgumentException("monto debe ser mayor a cero");
    return total;
  }

  /** Valida agrupación de miles (1-3 dígitos, luego grupos de 3) y la quita. */
  static String quitarMiles(String s,char sep){
    String[] grupos=s.split(java.util.regex.Pattern.quote(String.valueOf(sep)),-1);
    if(grupos.length<2) return s;
    if(grupos[0].isEmpty()||grupos[0].length()>3)
      throw new IllegalArgumentException("monto ambiguo: revisa los separadores de miles");
    StringBuilder sb=new StringBuilder(grupos[0]);
    for(int i=1;i<grupos.length;i++){
      if(grupos[i].length()!=3)
        throw new IllegalArgumentException("monto ambiguo: revisa los separadores de miles");
      sb.append(grupos[i]);
    }
    return sb.toString();
  }

  /** Fecha ISO estricta AAAA-MM-DD y real (2027-02-30 no pasa). */
  public static boolean fechaIsoValida(String f){
    if(f==null||!f.matches("\\d{4}-\\d{2}-\\d{2}")) return false;
    int anio=Integer.parseInt(f.substring(0,4));
    int mes=Integer.parseInt(f.substring(5,7));
    int dia=Integer.parseInt(f.substring(8,10));
    return fechaReal(anio,mes,dia);
  }
  static boolean fechaReal(int anio,int mes,int dia){
    if(mes<1||mes>12||dia<1) return false;
    int[] dias={31,esBisiesto(anio)?29:28,31,30,31,30,31,31,30,31,30,31};
    return dia<=dias[mes-1];
  }
  static boolean esBisiesto(int anio){ return anio%4==0&&(anio%100!=0||anio%400==0); }
  /** ISO interno AAAA-MM-DD -> visible dd/mm/aa. Si no es válida, devuelve el texto tal cual. */
  public static String fechaVisible(String iso){
    if(!fechaIsoValida(iso)) return iso==null?"":iso;
    return iso.substring(8,10)+"/"+iso.substring(5,7)+"/"+iso.substring(2,4);
  }
  /** Visible dd/mm/aa -> ISO interno AAAA-MM-DD (aa = 20aa). Lanza si no es fecha real. */
  public static String fechaIsoDesdeVisible(String visible){
    if(visible==null||!visible.trim().matches("\\d{2}/\\d{2}/\\d{2}"))
      throw new IllegalArgumentException("Fecha inválida, usa dd/mm/aa");
    String v=visible.trim();
    int dia=Integer.parseInt(v.substring(0,2));
    int mes=Integer.parseInt(v.substring(3,5));
    int anio=2000+Integer.parseInt(v.substring(6,8));
    if(!fechaReal(anio,mes,dia)) throw new IllegalArgumentException("Fecha inválida, usa dd/mm/aa");
    return String.format("%04d-%02d-%02d",anio,mes,dia);
  }

  /** Saldo visible u oculto con el ojo: máscara compacta tipo monto
      ($•••.••, v2.2) para que mostrar/ocultar no cambie el tamaño del texto;
      no revela monto ni signo. */
  public static String dineroVisible(long centavos,boolean visible){
    return visible?dinero(centavos):"$\u2022\u2022\u2022.\u2022\u2022";
  }

  public static String csvEscape(String s){ return "\""+s.replace("\"","\"\"")+"\""; }
}
