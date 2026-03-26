package ch.bbw.pr.tresorbackend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * PasswordEncryptService
 * Hashes passwords with BCrypt + Pepper.
 * Salt is embedded automatically inside the BCrypt hash.
 * @author Peter Rutschmann
 */
@Service
public class PasswordEncryptService {

   private final BCryptPasswordEncoder encoder;
   private final String pepper;

   public PasswordEncryptService(@Value("${PEPPER:TresorPepper42!}") String pepper) {
      this.encoder = new BCryptPasswordEncoder(12);
      this.pepper = pepper;
   }

   public String hashPassword(String password) {
      return encoder.encode(password + pepper);
   }

   public boolean passwordMatches(String rawPassword, String hashedPassword) {
      return encoder.matches(rawPassword + pepper, hashedPassword);
   }
}
