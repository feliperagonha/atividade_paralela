public class Capacidade extends Comunicado
{
    private int quantidadeDeProcessadores;

    public Capacidade (int quantidadeDeProcessadores)
    {
        this.quantidadeDeProcessadores = quantidadeDeProcessadores;
    }

    public int getQuantidadeDeProcessadores ()
    {
        return this.quantidadeDeProcessadores;
    }

    public String toString ()
    {
        return (""+this.quantidadeDeProcessadores);
    }
}
