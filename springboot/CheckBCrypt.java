import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
public class CheckBCrypt {
  public static void main(String[] args) {
    String raw = "123456";
    String encoded = "$2a$12$7epEHIkD1veZqE62PENPk.K7xQZIeTM7OTOHd.pMJtDTWvKRZO.Bq";
    System.out.println(new BCryptPasswordEncoder(12).matches(raw, encoded));
  }
}
