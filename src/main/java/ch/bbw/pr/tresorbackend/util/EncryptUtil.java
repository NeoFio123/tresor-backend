package ch.bbw.pr.tresorbackend.util;

import org.jasypt.encryption.pbe.StandardPBEStringEncryptor;
import org.jasypt.iv.RandomIvGenerator;

/**
 * EncryptUtil
 * Encrypts and decrypts content using AES-256 (PBEWithHmacSHA256AndAES_256).
 * The secretKey is user-specific: encryptPassword + userSalt.
 * Each user has an individual encryption key via their unique salt.
 * @author Peter Rutschmann
 */
public class EncryptUtil {

   private final StandardPBEStringEncryptor encryptor;

   public EncryptUtil(String secretKey) {
      encryptor = new StandardPBEStringEncryptor();
      encryptor.setPassword(secretKey);
      encryptor.setAlgorithm("PBEWithHmacSHA256AndAES_256");
      encryptor.setIvGenerator(new RandomIvGenerator());
   }

   public String encrypt(String data) {
      return encryptor.encrypt(data);
   }

   public String decrypt(String data) {
      return encryptor.decrypt(data);
   }

   public static String generateSalt() {
      byte[] saltBytes = new byte[16];
      new java.security.SecureRandom().nextBytes(saltBytes);
      return java.util.Base64.getEncoder().encodeToString(saltBytes);
   }
}
