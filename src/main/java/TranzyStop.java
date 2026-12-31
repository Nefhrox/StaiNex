// stop data returned by Tranzy API
public record TranzyStop(int id, String name, double latitude, double longitude)
{
    public TranzyStop
    {
        // stop must have a name for riders
        if (name == null || name.isBlank())
        {
            throw new IllegalArgumentException("Stop name must not be blank");
        }

        // reject invalid coordinates, including NaN and infinity
        if (!(latitude >= -90.0 && latitude <= 90.0))
        {
            throw new IllegalArgumentException("Stop latitude out of range: " + latitude);
        }

        if (!(longitude >= -180.0 && longitude <= 180.0))
        {
            throw new IllegalArgumentException("Stop longitude out of range: " + longitude);
        }
    }
}
