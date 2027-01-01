import com.josue.gastos.*; import java.util.*;
public class TestCalculos{ public static void main(String[] a){
 assert Calculos.balance(Arrays.asList(new long[]{1,10000},new long[]{0,2500}))==7500;
 assert Calculos.dinero(7500).equals("$75.00"); assert Calculos.dinero(-123).equals("-$1.23");
 assert Calculos.parsearMonto("150.50")==15050; assert Calculos.csvEscape("a\"b").equals("\"a\"\"b\"");
 assert VersionUtil.esMasNueva("v1.2","1.1");
 assert !VersionUtil.esMasNueva("v1.1","1.1");
 assert VersionUtil.comparar("1.10","1.9")>0;
 assert Seguridad.pinValido("1234")&&!Seguridad.pinValido("123")&&!Seguridad.pinValido("12a4");
 String sal=Seguridad.nuevaSal(); String h=Seguridad.hashPin("1234",sal);
 assert Seguridad.pinCorrecto("1234",sal,h)&&!Seguridad.pinCorrecto("9999",sal,h);
 System.out.println("TESTS_OK 10/10"); } }
