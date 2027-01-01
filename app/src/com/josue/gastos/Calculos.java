package com.josue.gastos;
import java.util.*;
public class Calculos {
  public static long balance(List<long[]> movs){ long b=0; for(long[] m:movs) b+= m[0]==1? m[1] : -m[1]; return b; }
  public static String dinero(long centavos){
    long a=Math.abs(centavos); return (centavos<0?"-$":"$")+(a/100)+"."+String.format("%02d",a%100);
  }
  public static long parsearMonto(String s){
    s=s.trim().replace("$","").replace(",","");
    if(s.isEmpty()) throw new IllegalArgumentException("monto vacío");
    double d=Double.parseDouble(s); if(d<=0) throw new IllegalArgumentException("monto debe ser mayor a cero");
    return Math.round(d*100);
  }
  public static String csvEscape(String s){ return "\""+s.replace("\"","\"\"")+"\""; }
}
