package com.josue.gastos;
public class VersionUtil {
  /** Compara versiones tipo 1.1 / v1.10.2. Devuelve >0 si a>b. */
  public static int comparar(String a,String b){
    int[] x=partes(a), y=partes(b);
    for(int i=0;i<Math.max(x.length,y.length);i++){
      int vx=i<x.length?x[i]:0, vy=i<y.length?y[i]:0;
      if(vx!=vy) return vx-vy;
    }
    return 0;
  }
  static int[] partes(String v){
    if(v==null) return new int[]{0};
    v=v.trim(); if(v.startsWith("v")||v.startsWith("V")) v=v.substring(1);
    int corte=v.length();
    for(int i=0;i<v.length();i++){ char c=v.charAt(i); if(!(Character.isDigit(c)||c=='.')){corte=i;break;} }
    v=v.substring(0,corte); if(v.isEmpty()) return new int[]{0};
    String[] p=v.split("\\."); int[] r=new int[p.length];
    for(int i=0;i<p.length;i++){ try{r[i]=Integer.parseInt(p[i]);}catch(Exception e){r[i]=0;} }
    return r;
  }
  public static boolean esMasNueva(String remota,String actual){ return comparar(remota,actual)>0; }
}
