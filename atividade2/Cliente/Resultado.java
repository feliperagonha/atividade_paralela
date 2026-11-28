public class Resultado extends Comunicado
{
    private byte[] vetorResultante;

    public Resultado (byte[] vetorResultante)
    {
        this.vetorResultante = vetorResultante;
    }

    public byte[] getVetorResultante ()
    {
        return this.vetorResultante;
    }

    public String toString ()
    {
        return ("vetor com "+this.vetorResultante.length+" elementos");
    }
}
