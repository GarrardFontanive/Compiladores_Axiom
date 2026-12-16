package src;

public class Main {

    public static void main(String[] args) {
        Compilador compilador = new Compilador();

        if (args.length == 0) {
            new TerminalInterativo(compilador).iniciar();
            return;
        }

        int codigoSaida = new InterfaceCLI(compilador).executar(args);
        if (codigoSaida != 0) {
            System.exit(codigoSaida);
        }
    }
}
