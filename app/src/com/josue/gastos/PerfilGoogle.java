package com.josue.gastos;

/** Perfil Google local (v2.2): solo nombre/correo/foto para mostrar.
    No es una cuenta de la app ni sube movimientos: los datos siguen
    locales en SQLite y la app funciona offline con el perfil cacheado. */
public final class PerfilGoogle {
  private PerfilGoogle(){}

  public static String nombreVisible(String nombre,String correo){
    if(nombre!=null&&!nombre.trim().isEmpty()) return nombre.trim();
    if(correo!=null&&correo.contains("@")) return correo.substring(0,correo.indexOf('@'));
    return "Gastos Diarios";
  }
  public static String inicial(String nombre,String correo){
    String n=nombreVisible(nombre,correo).trim();
    return n.isEmpty()?"G":n.substring(0,1).toUpperCase(java.util.Locale.ROOT);
  }
  public static boolean correoValido(String correo){
    return correo!=null&&correo.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
  }
  /** Solo se descarga la foto si viene de un host de Google por HTTPS. */
  public static boolean fotoGoogleValida(String url){
    if(url==null) return false;
    try{
      java.net.URI u=new java.net.URI(url.trim());
      String host=u.getHost();
      return "https".equalsIgnoreCase(u.getScheme())&&host!=null
        &&(host.equals("googleusercontent.com")||host.endsWith(".googleusercontent.com")
           ||host.equals("google.com")||host.endsWith(".google.com"));
    }catch(Exception e){ return false; }
  }
}
