import java.io.IOException;
import java.util.Map;

public class TranzyCheck
{
    public static void main(String[] args)
    {
        try
        {
            Map<Integer, String> agencies = TranzyClient.load_agencies();

            // Chisinau agency must be present in the API answer
            if (!"RTEC&PUA Chisinau".equals(agencies.get(4)))
            {
                throw new IllegalStateException("Chisinau agency 4 was not found: " + agencies);
            }

            System.out.println("Tranzy check passed: " + agencies.size() + " agencies loaded, agency 4 = " + agencies.get(4));
        }
        catch (IOException exception)
        {
            System.err.println("Tranzy check failed: " + exception.getMessage());
            System.exit(1);
        }
        catch (InterruptedException exception)
        {
            Thread.currentThread().interrupt();
            System.err.println("Tranzy check interrupted");
            System.exit(1);
        }
        catch (IllegalStateException exception)
        {
            System.err.println(exception.getMessage());
            System.exit(1);
        }
    }
}