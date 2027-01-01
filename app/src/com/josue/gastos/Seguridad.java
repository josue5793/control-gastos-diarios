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
  /**
   * Espera tras intentos fallidos de PIN (backoff): 2 intentos libres,
   * luego 30 s, 1 min, 2 min, 5 min y tope 15 min. El contador y el
   * instante de desbloqueo se persisten en SharedPreferences ("ajustes"),
   * así cerrar la app no reinicia la espera. Nota: usa el reloj del
   * equipo; adelantar la hora podría acortarla (riesgo aceptado, la
   * huella sigue disponible).
   */
  public static long esperaPinSegundos(int intentosFallidos){
    if(intentosFallidos<=2) return 0;
    switch(intentosFallidos){
      case 3: return 30;
      case 4: return 60;
      case 5: return 120;
      case 6: return 300;
      default: return 900;
    }
  }
  static String hex(byte[] b){ StringBuilder s=new StringBuilder();
    for(byte x:b) s.append(String.format("%02x",x)); return s.toString(); }
}
