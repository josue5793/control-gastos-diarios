package com.josue.gastos;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
public class Seguridad {
  public static boolean pinValido(String pin){
    if(pin==null||pin.length()<4||pin.length()>6) return false;
    for(char c:pin.toCharArray()) if(!Character.isDigit(c)) return false;
    return true;
  }
  public static String nuevaSal(){
    byte[] b=new byte[16]; new SecureRandom().nextBytes(b); return hex(b);
  }
  public static String hashPin(String pin,String sal){
    try{
      MessageDigest md=MessageDigest.getInstance("SHA-256");
      byte[] d=md.digest((sal+":"+pin).getBytes(StandardCharsets.UTF_8));
      // Estirar el hash para encarecer fuerza bruta offline
      for(int i=0;i<10000;i++) d=md.digest(d);
      return hex(d);
    }catch(Exception e){ throw new RuntimeException(e); }
  }
  public static boolean pinCorrecto(String pin,String sal,String hashGuardado){
    if(pin==null||sal==null||hashGuardado==null) return false;
    return MessageDigest.isEqual(hashPin(pin,sal).getBytes(StandardCharsets.UTF_8),
                                 hashGuardado.getBytes(StandardCharsets.UTF_8));
  }
  static String hex(byte[] b){ StringBuilder s=new StringBuilder();
    for(byte x:b) s.append(String.format("%02x",x)); return s.toString(); }
}
