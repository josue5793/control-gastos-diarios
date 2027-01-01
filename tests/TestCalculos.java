import com.josue.gastos.*; import java.util.*;
public class TestCalculos{
  static int n=0;
  static void eq(long esperado,long real){ n++; if(esperado!=real) throw new AssertionError("esperado "+esperado+" real "+real); }
  static void eq(String esperado,String real){ n++; if(!esperado.equals(real)) throw new AssertionError("esperado "+esperado+" real "+real); }
  static void ok(boolean b){ n++; if(!b) throw new AssertionError("se esperaba verdadero"); }
  static void rechaza(String monto){ n++;
    try{ Calculos.parsearMonto(monto); throw new AssertionError("debió rechazar: "+monto); }
    catch(IllegalArgumentException esperado){} }
  public static void main(String[] a){
    eq(7500,Calculos.balance(Arrays.asList(new long[]{1,10000},new long[]{0,2500})));
    // Formato con separador de miles
    eq("$75.00",Calculos.dinero(7500));
    eq("-$1.23",Calculos.dinero(-123));
    eq("$1,234.50",Calculos.dinero(123450));
    eq("-$1,234.50",Calculos.dinero(-123450));
    eq("$1,000,000.00",Calculos.dinero(100000000L));
    eq("$0.00",Calculos.dinero(0));
    // Parseo: coma de miles, coma decimal, punto decimal, símbolo $
    eq(150000,Calculos.parsearMonto("1,500"));
    eq(15050,Calculos.parsearMonto("150,50"));
    eq(15050,Calculos.parsearMonto("150.50"));
    eq(123450,Calculos.parsearMonto("$1,234.50"));
    eq(150050,Calculos.parsearMonto("1.500,50"));
    eq(15000,Calculos.parsearMonto("150"));
    eq(15050,Calculos.parsearMonto("150,5"));
    // Ambiguos/inválidos: se rechazan, nunca se adivinan
    rechaza("150.500"); rechaza("1,23,456"); rechaza("1.2.3");
    rechaza(""); rechaza("abc"); rechaza("0"); rechaza("-50"); rechaza("12,3456");
    eq("\"a\"\"b\"",Calculos.csvEscape("a\"b"));
    ok(VersionUtil.esMasNueva("v1.3","1.2"));
    ok(!VersionUtil.esMasNueva("v1.2","1.2"));
    ok(VersionUtil.comparar("1.10","1.9")>0);
    ok(Seguridad.pinValido("1234")&&!Seguridad.pinValido("123")&&!Seguridad.pinValido("12a4"));
    String sal=Seguridad.nuevaSal(); String h=Seguridad.hashPin("1234",sal);
    ok(Seguridad.pinCorrecto("1234",sal,h)&&!Seguridad.pinCorrecto("9999",sal,h));
    // Backoff PIN
    eq(0,Seguridad.esperaPinSegundos(0));
    eq(0,Seguridad.esperaPinSegundos(2));
    eq(30,Seguridad.esperaPinSegundos(3));
    eq(60,Seguridad.esperaPinSegundos(4));
    ok(Seguridad.esperaPinSegundos(10)>=Seguridad.esperaPinSegundos(5));
    // Fecha visible dd/mm/aa <-> ISO interno
    eq("01/01/27",Calculos.fechaVisible("2027-01-01"));
    eq("31/12/26",Calculos.fechaVisible("2026-12-31"));
    eq("2027-01-01",Calculos.fechaIsoDesdeVisible("01/01/27"));
    eq("2028-02-29",Calculos.fechaIsoDesdeVisible("29/02/28"));
    ok(Calculos.fechaIsoValida("2028-02-29")&&!Calculos.fechaIsoValida("2027-02-29"));
    ok(!Calculos.fechaIsoValida("2027-02-30")&&!Calculos.fechaIsoValida("01/01/27"));
    n++; try{ Calculos.fechaIsoDesdeVisible("30/02/27"); throw new AssertionError("debió rechazar 30/02/27"); }
    catch(IllegalArgumentException esperado){}
    n++; try{ Calculos.fechaIsoDesdeVisible("2027-01-01"); throw new AssertionError("debió rechazar ISO como visible"); }
    catch(IllegalArgumentException esperado){}
    // Ojo mostrar/ocultar saldo (v1.7): oculto no revela monto ni signo
    eq("$1,234.50",Calculos.dineroVisible(123450,true));
    eq("$\u2022\u2022\u2022\u2022\u2022\u2022",Calculos.dineroVisible(123450,false));
    eq(Calculos.dineroVisible(-500,false),Calculos.dineroVisible(999999,false));
    // Categorías propias de ingreso separadas de egreso (v1.8)
    eq(7,Calculos.CATEGORIAS_EGRESO.length);
    eq(9,Calculos.CATEGORIAS_INGRESO.length);
    for(String c:Calculos.CATEGORIAS_INGRESO) ok(!Calculos.categoriaValida(0,c));
    for(String c:Calculos.CATEGORIAS_EGRESO) ok(!Calculos.categoriaValida(1,c));
    ok(Calculos.categoriaValida(1,"Sueldo")&&Calculos.categoriaValida(1,"Capital inicial"));
    ok(Calculos.categoriaValida(0,"Comida")&&Calculos.categoriaValida(0,"Trabajo"));
    // Migración de datos existentes (idempotente, sin perder la original)
    eq("Sueldo",Calculos.categoriaMigrada(1,"Sueldo"));
    eq("Ventas",Calculos.categoriaMigrada(1,"Ventas"));
    eq("Honorarios",Calculos.categoriaMigrada(1,"Trabajo"));
    eq("Otro ingreso",Calculos.categoriaMigrada(1,"Otro"));
    eq("Otro ingreso",Calculos.categoriaMigrada(1,"Comida"));
    eq("Otro",Calculos.categoriaMigrada(0,"Sueldo"));
    eq("Comida",Calculos.categoriaMigrada(0,"Comida"));
    eq("Otro ingreso",Calculos.categoriaMigrada(1,null));
    eq("Otro",Calculos.categoriaMigrada(0,""));
    eq("Capital inicial",Calculos.categoriaMigrada(1,Calculos.categoriaMigrada(1,"Capital inicial")));
    eq("Capital inicial · Antes: Otro",Calculos.notaTrasMigracion("Capital inicial","Otro","Otro ingreso"));
    eq("Antes: Comida",Calculos.notaTrasMigracion("","Comida","Otro ingreso"));
    eq("Sin cambio",Calculos.notaTrasMigracion("Sin cambio","Sueldo","Sueldo"));
    eq("Capital inicial · Antes: Otro",
       Calculos.notaTrasMigracion("Capital inicial · Antes: Otro","Otro","Otro ingreso"));
    // Temas/paletas v1.9: contraste AA en combinaciones de la interfaz
    ok(Temas.PALETAS.length>=5);
    eq("azul_dorado",Temas.porClave(null).clave);
    eq("azul_dorado",Temas.porClave("inventado").clave);
    eq("violeta",Temas.porClave("violeta").clave);
    for(Temas.Paleta pal:Temas.PALETAS){
      ok(Temas.contraste(0xFFFFFFFF,pal.primario)>=4.5);
      ok(Temas.contraste(0xFFFFFFFF,pal.acento)>=4.5);
      ok(Temas.contraste(pal.texto,pal.fondo)>=4.5);
      ok(Temas.contraste(pal.texto,pal.superficie)>=4.5);
      ok(Temas.contraste(pal.gris,pal.fondo)>=4.5);
      ok(Temas.contraste(pal.gris,pal.superficie)>=4.5);
      ok(Temas.contraste(pal.primario,pal.superficie)>=4.5);
      ok(Temas.contraste(pal.acento,pal.superficie)>=4.5);
    }
    ok(Temas.contraste(0xFF000000,0xFFFFFFFF)>20.9);
    // Diagrama EER / esquema SQLite (v2.0): modelo honesto y seguro
    eq("gastos.db",EsquemaBd.BASE_DATOS);
    eq("movimientos",EsquemaBd.TABLA_FISICA);
    eq(6,EsquemaBd.CAMPOS_MOVIMIENTOS.length);
    eq("id",EsquemaBd.CAMPOS_MOVIMIENTOS[0]);
    eq("fecha",EsquemaBd.CAMPOS_MOVIMIENTOS[5]);
    ok(EsquemaBd.esPk("id")&&!EsquemaBd.esPk("monto"));
    ok(EsquemaBd.camposCoinciden(new String[]{"id","tipo","monto","categoria","nota","fecha"}));
    ok(!EsquemaBd.camposCoinciden(new String[]{"id","tipo","monto"}));
    ok(!EsquemaBd.camposCoinciden(null));
    eq(3,EsquemaBd.ENTIDADES.length);
    eq(3,EsquemaBd.RELACIONES.length);
    ok(EsquemaBd.RELACIONES[0].contains("1")&&EsquemaBd.RELACIONES[0].contains("N"));
    ok(EsquemaBd.descripcionAccesible().contains("no tablas"));
    ok(!EsquemaBd.descripcionAccesible().contains("Capital inicial"));
    System.out.println("TESTS_OK "+n+"/"+n);
  }
}
