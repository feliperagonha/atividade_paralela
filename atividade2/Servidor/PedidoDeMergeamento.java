public class PedidoDeMergeamento extends Comunicado
{
    private byte[] vetor1;
    private byte[] vetor2;

    public PedidoDeMergeamento (byte[] vetor1, byte[] vetor2)
    {
        this.vetor1 = vetor1;
        this.vetor2 = vetor2;
    }

    public byte[] getVetor1 ()
    {
        return this.vetor1;
    }

    public byte[] getVetor2 ()
    {
        return this.vetor2;
    }

    public String toString ()
    {
        return ("mergear "+this.vetor1.length+" + "+this.vetor2.length+" elementos");
    }
}
