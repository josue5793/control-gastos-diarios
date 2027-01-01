package com.josue.gastos;

/**
 * Paletas de color de la app (v1.9). Lógica pura, sin Android, para poder
 * probarla en tests: cada paleta cumple contraste AA (>= 4.5:1) en las
 * combinaciones que la interfaz usa (blanco sobre primario/acento,
 * texto y gris sobre fondo/superficie, primario y acento sobre superficie).
 * La elección se guarda en SharedPreferences ("tema") y se aplica al instante.
 */
public class Temas {
  public static class Paleta {
    public final String clave, nombre;
    public final int primario, acento, fondo, superficie, texto, gris, borde;
    Paleta(String clave,String nombre,int primario,int acento,int fondo,
           int superficie,int texto,int gris,int borde){
      this.clave=clave; this.nombre=nombre; this.primario=primario; this.acento=acento;
      this.fondo=fondo; this.superficie=superficie; this.texto=texto; this.gris=gris; this.borde=borde;
    }
  }

  public static final Paleta[] PALETAS={
    // clave, nombre, primario, acento, fondo, superficie, texto, gris, borde
    new Paleta("azul_dorado","Azul dorado",0xFF0B4F9E,0xFF92400E,0xFFEEF5FF,0xFFFFFFFF,0xFF102A43,0xFF47617A,0xFFB9D2F2),
    new Paleta("esmeralda","Esmeralda",0xFF047857,0xFFC2410C,0xFFECFDF5,0xFFFFFFFF,0xFF123B2A,0xFF3F6255,0xFFA7E8C8),
    new Paleta("coral","Coral vivo",0xFFC2410C,0xFF0F766E,0xFFFFF4ED,0xFFFFFFFF,0xFF3F2415,0xFF6B4A3A,0xFFF6C9A8),
    new Paleta("violeta","Violeta",0xFF6D28D9,0xFFB45309,0xFFF5F0FF,0xFFFFFFFF,0xFF2E1065,0xFF5B4A7A,0xFFD6C2F5),
    new Paleta("turquesa","Turquesa",0xFF0F766E,0xFFBE185D,0xFFECFEFF,0xFFFFFFFF,0xFF123B3C,0xFF3F6466,0xFFA5E8EA),
    new Paleta("vino","Rojo vino",0xFF9F1239,0xFF0F766E,0xFFFFF1F2,0xFFFFFFFF,0xFF3F1220,0xFF6B4552,0xFFF3B8C6),
  };

  /** Paleta por clave guardada; desconocida o nula -> la primera (Azul dorado). */
  public static Paleta porClave(String clave){
    if(clave!=null) for(Paleta p:PALETAS) if(p.clave.equals(clave)) return p;
    return PALETAS[0];
  }

  /** Razón de contraste WCAG entre dos colores ARGB (1.0 a 21.0). */
  public static double contraste(int a,int b){
    double la=luminancia(a), lb=luminancia(b);
    double mayor=Math.max(la,lb), menor=Math.min(la,lb);
    return (mayor+0.05)/(menor+0.05);
  }
  static double luminancia(int color){
    return 0.2126*lineal((color>>16)&0xFF)
         + 0.7152*lineal((color>>8)&0xFF)
         + 0.0722*lineal(color&0xFF);
  }
  static double lineal(int canal){
    double c=canal/255.0;
    return c<=0.03928? c/12.92 : Math.pow((c+0.055)/1.055,2.4);
  }
}
