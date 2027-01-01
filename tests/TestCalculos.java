import com.josue.gastos.Calculos; import java.util.*;
public class TestCalculos{ public static void main(String[] a){
 assert Calculos.balance(Arrays.asList(new long[]{1,10000},new long[]{0,2500}))==7500;
 assert Calculos.dinero(7500).equals("$75.00"); assert Calculos.dinero(-123).equals("-$1.23");
 assert Calculos.parsearMonto("150.50")==15050; assert Calculos.csvEscape("a\"b").equals("\"a\"\"b\"");
 System.out.println("TESTS_OK 5/5"); } }
