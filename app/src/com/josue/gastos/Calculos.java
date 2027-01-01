package com.josue.gastos;
import java.util.*;
public class Calculos {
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

  public static String csvEscape(String s){ return "\""+s.replace("\"","\"\"")+"\""; }
}
