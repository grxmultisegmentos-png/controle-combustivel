package br.com.controlecombustivel;

/** Um registro de abastecimento. */
public class Abastecimento {
    public long id;          // 0 = ainda não salvo
    public long data;        // data em milissegundos
    public String placa = "";
    public long kmInicial;
    public long kmFinal;
    public double litros;
    public double valor;     // valor total em R$ (0 = não informado)
    public String obs = "";

    public long kmRodados() {
        return kmFinal - kmInicial;
    }

    /** Consumo médio em km/l. */
    public double consumo() {
        return litros > 0 ? kmRodados() / litros : 0;
    }
}
