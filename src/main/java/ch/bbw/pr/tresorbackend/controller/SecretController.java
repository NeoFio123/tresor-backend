package ch.bbw.pr.tresorbackend.controller;

import ch.bbw.pr.tresorbackend.model.Secret;
import ch.bbw.pr.tresorbackend.model.NewSecret;
import ch.bbw.pr.tresorbackend.model.EncryptCredentials;
import ch.bbw.pr.tresorbackend.model.User;
import ch.bbw.pr.tresorbackend.service.SecretService;
import ch.bbw.pr.tresorbackend.service.UserService;
import ch.bbw.pr.tresorbackend.util.EncryptUtil;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.jasypt.exceptions.EncryptionOperationNotPossibleException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * SecretController
 * Secrets are encrypted with AES-256 using an individual key per user.
 * The key is derived from: encryptPassword + userSalt (unique per user).
 * @author Peter Rutschmann
 */
@RestController
@AllArgsConstructor
@RequestMapping("api/secrets")
public class SecretController {

   private SecretService secretService;
   private UserService userService;

   // Build individual encryption key: encryptPassword + per-user salt
   private String buildEncryptKey(String encryptPassword, String userSalt) {
      return encryptPassword + (userSalt != null ? userSalt : "");
   }

   // create secret REST API
   @CrossOrigin(origins = "${CROSS_ORIGIN}")
   @PostMapping
   public ResponseEntity<String> createSecret2(@Valid @RequestBody NewSecret newSecret, BindingResult bindingResult) {
      if (bindingResult.hasErrors()) {
         List<String> errors = bindingResult.getFieldErrors().stream()
               .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
               .collect(Collectors.toList());

         JsonArray arr = new JsonArray();
         errors.forEach(arr::add);
         JsonObject obj = new JsonObject();
         obj.add("message", arr);
         String json = new Gson().toJson(obj);
         System.out.println("SecretController.createSecret, validation fails: " + json);
         return ResponseEntity.badRequest().body(json);
      }
      System.out.println("SecretController.createSecret, input validation passed");

      User user = userService.findByEmail(newSecret.getEmail());
      if (user == null) return ResponseEntity.notFound().build();

      // Generate individual salt for this user if not yet set
      if (user.getSalt() == null || user.getSalt().isEmpty()) {
         String newSalt = EncryptUtil.generateSalt();
         userService.updateSalt(user.getId(), newSalt);
         user.setSalt(newSalt);
         System.out.println("SecretController.createSecret, new individual salt generated for user " + user.getId());
      }

      // Encrypt with individual key = encryptPassword + userSalt
      String encryptKey = buildEncryptKey(newSecret.getEncryptPassword(), user.getSalt());
      Secret secret = new Secret(
            null,
            user.getId(),
            new EncryptUtil(encryptKey).encrypt(newSecret.getContent().toString())
      );
      secretService.createSecret(secret);
      System.out.println("SecretController.createSecret, secret saved in db");

      JsonObject obj = new JsonObject();
      obj.addProperty("answer", "Secret saved");
      String json = new Gson().toJson(obj);
      return ResponseEntity.accepted().body(json);
   }

   // Get secrets by userId with decryption
   @CrossOrigin(origins = "${CROSS_ORIGIN}")
   @PostMapping("/byuserid")
   public ResponseEntity<List<Secret>> getSecretsByUserId(@RequestBody EncryptCredentials credentials) {
      System.out.println("SecretController.getSecretsByUserId " + credentials);

      User user = userService.getUserById(credentials.getUserId());
      if (user == null) return ResponseEntity.notFound().build();

      List<Secret> secrets = secretService.getSecretsByUserId(credentials.getUserId());
      if (secrets.isEmpty()) {
         System.out.println("SecretController.getSecretsByUserId secret isEmpty");
         return ResponseEntity.notFound().build();
      }

      String encryptKey = buildEncryptKey(credentials.getEncryptPassword(), user.getSalt());
      for (Secret secret : secrets) {
         try {
            secret.setContent(new EncryptUtil(encryptKey).decrypt(secret.getContent()));
         } catch (EncryptionOperationNotPossibleException e) {
            System.out.println("SecretController.getSecretsByUserId decrypt failed: " + e.getMessage());
            secret.setContent("not decryptable. Wrong password?");
         }
      }

      System.out.println("SecretController.getSecretsByUserId " + secrets);
      return ResponseEntity.ok(secrets);
   }

   // Get secrets by email with decryption
   @CrossOrigin(origins = "${CROSS_ORIGIN}")
   @PostMapping("/byemail")
   public ResponseEntity<List<Secret>> getSecretsByEmail(@RequestBody EncryptCredentials credentials) {
      System.out.println("SecretController.getSecretsByEmail " + credentials);

      User user = userService.findByEmail(credentials.getEmail());
      if (user == null) return ResponseEntity.notFound().build();

      List<Secret> secrets = secretService.getSecretsByUserId(user.getId());
      if (secrets.isEmpty()) {
         System.out.println("SecretController.getSecretsByEmail secret isEmpty");
         return ResponseEntity.notFound().build();
      }

      String encryptKey = buildEncryptKey(credentials.getEncryptPassword(), user.getSalt());
      for (Secret secret : secrets) {
         try {
            secret.setContent(new EncryptUtil(encryptKey).decrypt(secret.getContent()));
         } catch (EncryptionOperationNotPossibleException e) {
            System.out.println("SecretController.getSecretsByEmail decrypt failed: " + e.getMessage());
            secret.setContent("not decryptable. Wrong password?");
         }
      }

      System.out.println("SecretController.getSecretsByEmail " + secrets);
      return ResponseEntity.ok(secrets);
   }

   // Get all secrets (admin)
   @CrossOrigin(origins = "${CROSS_ORIGIN}")
   @GetMapping
   public ResponseEntity<List<Secret>> getAllSecrets() {
      List<Secret> secrets = secretService.getAllSecrets();
      return new ResponseEntity<>(secrets, HttpStatus.OK);
   }

   // Update secret
   @CrossOrigin(origins = "${CROSS_ORIGIN}")
   @PutMapping("{id}")
   public ResponseEntity<String> updateSecret(
         @PathVariable("id") Long secretId,
         @Valid @RequestBody NewSecret newSecret,
         BindingResult bindingResult) {

      if (bindingResult.hasErrors()) {
         List<String> errors = bindingResult.getFieldErrors().stream()
               .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
               .collect(Collectors.toList());

         JsonArray arr = new JsonArray();
         errors.forEach(arr::add);
         JsonObject obj = new JsonObject();
         obj.add("message", arr);
         String json = new Gson().toJson(obj);
         System.out.println("SecretController.updateSecret, validation fails: " + json);
         return ResponseEntity.badRequest().body(json);
      }

      Secret dbSecret = secretService.getSecretById(secretId);
      if (dbSecret == null) {
         JsonObject obj = new JsonObject();
         obj.addProperty("answer", "Secret not found in db");
         return ResponseEntity.badRequest().body(new Gson().toJson(obj));
      }

      User user = userService.findByEmail(newSecret.getEmail());
      if (user == null) return ResponseEntity.notFound().build();

      if (!dbSecret.getUserId().equals(user.getId())) {
         JsonObject obj = new JsonObject();
         obj.addProperty("answer", "Secret has not same user id");
         return ResponseEntity.badRequest().body(new Gson().toJson(obj));
      }

      String encryptKey = buildEncryptKey(newSecret.getEncryptPassword(), user.getSalt());
      try {
         new EncryptUtil(encryptKey).decrypt(dbSecret.getContent());
      } catch (EncryptionOperationNotPossibleException e) {
         JsonObject obj = new JsonObject();
         obj.addProperty("answer", "Password not correct.");
         return ResponseEntity.badRequest().body(new Gson().toJson(obj));
      }

      Secret secret = new Secret(
            secretId,
            user.getId(),
            new EncryptUtil(encryptKey).encrypt(newSecret.getContent().toString())
      );
      secretService.updateSecret(secret);
      System.out.println("SecretController.updateSecret, secret updated in db");

      JsonObject obj = new JsonObject();
      obj.addProperty("answer", "Secret updated");
      return ResponseEntity.accepted().body(new Gson().toJson(obj));
   }

   // Delete secret
   @CrossOrigin(origins = "${CROSS_ORIGIN}")
   @DeleteMapping("{id}")
   public ResponseEntity<String> deleteSecret(@PathVariable("id") Long secretId) {
      if (secretService.getSecretById(secretId) == null) {
         return ResponseEntity.notFound().build();
      }
      secretService.deleteSecret(secretId);
      System.out.println("SecretController.deleteSecret successfully: " + secretId);
      return new ResponseEntity<>("Secret successfully deleted!", HttpStatus.OK);
   }
}
