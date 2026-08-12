package it.hndigee.zoon.core.utils;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import java.util.Base64;

public class CryptUtils {

    final static String inputKey = "560A18CD-6346-4CF0-A2E8-671F9B6B9EA9";
    final static String passKey = "Wjh!Sqr$XybXyHjUtFd$?rT!";
    private String keyPassword;
    private AlgorithmName algorithmName;
    private AlgorithmTypes algorithmTypes;
    private IvParameterSpec ivParameterSpec;
    private SecretKey secretKey;
    private PrivateKey privateKey;
    private PublicKey publicKey;

    /**
     * Costruttore privato, restituisce l'istanza grazie ai metodi getInstance
     *
     * @param algorithmName  enum contenente il nome dell'algoritmo
     * @param algorithmTypes enum contenente il tipo di algoritmo
     * @param keyPassword    password per generare la secret key, può essere null e quindi viene utilizzata la password di defalut
     * @throws NoSuchAlgorithmException algoritmo non supportato
     * @throws InvalidKeySpecException  specifica di chiave non valida
     * @throws InvalidKeyException      chiave non valida
     */
    private CryptUtils(AlgorithmName algorithmName, AlgorithmTypes algorithmTypes, String keyPassword) throws NoSuchAlgorithmException, InvalidKeySpecException, InvalidKeyException {
        this.keyPassword = keyPassword;
        this.algorithmName = algorithmName;
        this.algorithmTypes = algorithmTypes;
        this.ivParameterSpec = getIvParameterSpec(algorithmTypes);
        if (algorithmName.label.equals("RSA")) {
            KeyPair keyPair = rsaKeyPairGenerator(algorithmName);
            this.privateKey = keyPair.getPrivate();
            this.publicKey = keyPair.getPublic();
        } else {
            if (keyPassword == null || keyPassword.isEmpty()) {
                this.secretKey = getKeyFromPassword(passKey, algorithmName);
            } else {
                this.secretKey = getKeyFromPassword(keyPassword, algorithmName);
            }

        }
    }

    /**
     * Metodo che restituisce l'istanza della classe, utilizza la secret key preimpostata nella classe.
     *
     * @param algorithmName  enum contenente il nome dell'algoritmo
     * @param algorithmTypes enum contenente il tipo di algoritmo
     */
    public static CryptUtils getInstance(AlgorithmName algorithmName, AlgorithmTypes algorithmTypes) throws NoSuchAlgorithmException, InvalidKeySpecException, InvalidKeyException {
        return new CryptUtils(algorithmName, algorithmTypes, null);
    }

    /**
     * Metodo che restituisce l'istanza della classe, permette di generare la secret key attraverso una password passata in input
     * NB: La password deve avere un numero minimo di caratteri per ogni Algoritmo usato, di seguito la lunghezza:
     * DES: minimo 8 caratteri
     * DESEDE: minimo 24 caratteri
     * AES, RSA: non c'è un minimo di caratteri ma si consiglia una password lunga
     *
     * @param algorithmName  enum contenente il nome dell'algoritmo
     * @param algorithmTypes enum contenente il tipo di algoritmo
     * @param keyPassword    password utile per generare la Secret key
     */
    public static CryptUtils getInstance(AlgorithmName algorithmName, AlgorithmTypes algorithmTypes, String keyPassword) throws NoSuchAlgorithmException, InvalidKeySpecException, InvalidKeyException {
        return new CryptUtils(algorithmName, algorithmTypes, keyPassword);
    }

    /**
     * Metodo interno che genera IvParameterSpec utile per la criptazione e decriptazione in base al tipo di algoritmo
     *
     * @param algorithmTypes enum contenente il tipo di algoritmo
     * @return istanza di IvParameterSpec
     */
    private static IvParameterSpec getIvParameterSpec(AlgorithmTypes algorithmTypes) {

        switch (algorithmTypes) {
            case AES_CBC_NO_PADDING:
            case AES_CBC_PKCS5PADDING:
                return new IvParameterSpec(new SecureRandom().generateSeed(16));
            case DES_CBC_NO_PADDING:
            case DES_CBC_PKCS5PADDING:
            case DESEDE_CBC_NO_PADDING:
            case DESEDE_CBC_PKCS5PADDING:
                return new IvParameterSpec(new SecureRandom().generateSeed(8));
            default:
                return null;

        }
    }

    /*
    Deprecato non viene più usato
     */
    @Deprecated
    private static int getKeySize(AlgorithmTypes algorithmTypes) {

        switch (algorithmTypes) {
            case AES_EBC_NO_PADDING:
            case AES_EBC_PKCS5PADDING:
            case AES_CBC_NO_PADDING:
            case AES_CBC_PKCS5PADDING:
                return 128;
            case DESEDE_EBC_NO_PADDING:
            case DESEDE_EBC_PKCS5PADDING:
            case DESEDE_CBC_NO_PADDING:
            case DESEDE_CBC_PKCS5PADDING:
                return 112;
            case RSA_EBC_OAEP_SHA256_MGF1_PADDING:
                return 256;
            default:
                return 56;
        }
    }

    /*
    Deprecato non viene più usato per generare la password
     */
    @Deprecated
    public static SecretKey generateKey(AlgorithmName algorithmName, AlgorithmTypes algorithmTypes) throws NoSuchAlgorithmException {
        KeyGenerator keyGenerator = KeyGenerator.getInstance(algorithmName.label);

        int n = getKeySize(algorithmTypes);

        keyGenerator.init(n);
        return keyGenerator.generateKey();
    }

    /**
     * Metodo utilizzato per generare la SecretKey dalla password
     *
     * @param password      password in formato stringa
     * @param algorithmName enum contenente il nome dell'algoritmo
     * @return istanza dell'oggetto SecretKey
     * @throws NoSuchAlgorithmException algoritmo non supportato
     * @throws InvalidKeySpecException  chiave specifica non valida
     * @throws InvalidKeyException      chiave non valida
     */
    public static SecretKey getKeyFromPassword(String password, AlgorithmName algorithmName)
            throws NoSuchAlgorithmException, InvalidKeySpecException, InvalidKeyException {

        SecretKeyFactory factory = null;
        KeySpec spec = null;
        switch (algorithmName) {
            case DES: {
                factory = SecretKeyFactory.getInstance(algorithmName.label);
                spec = new DESKeySpec(password.getBytes(StandardCharsets.UTF_8));
                break;
            }
            case DESEDE: {
                factory = SecretKeyFactory.getInstance(algorithmName.label);
                spec = new DESedeKeySpec(password.getBytes(StandardCharsets.UTF_8)); //24
                break;
            }
            case RSA:
            case AES: {
                factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
                spec = new PBEKeySpec(password.toCharArray(), inputKey.getBytes(StandardCharsets.UTF_8), 65536, 128);
                break;
            }
        }

        return new SecretKeySpec(factory.generateSecret(spec)
                .getEncoded(), algorithmName.label);
    }

    /**
     * Metodo utilizzato in caso di algoritmo RSA per generare le chiavi pubbliche e private
     *
     * @param algorithmName enum contenente il nome dell'algortimo
     * @return KeyPair
     * @throws NoSuchAlgorithmException algoritmo non supportato
     */
    public static KeyPair rsaKeyPairGenerator(AlgorithmName algorithmName) throws NoSuchAlgorithmException {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance(algorithmName.label);
        keyGen.initialize(1024);
        return keyGen.generateKeyPair();
    }

    /**
     * Metodo che effettua la criptazione di una stringa in base all'algoritmo scelto in fase di inizializzazione della classe
     *
     * @param text stringa da criptare
     * @return stringa criptata e convertita in base64
     * @throws Exception errore nella criptazione
     */
    public String encrypt(String text) throws Exception {

        if (!algorithmTypes.label.toUpperCase().contains(algorithmName.label.toUpperCase()))
            throw new Exception("The algorithm name has to match at the algorithm type");

        Cipher cipher = Cipher.getInstance(algorithmTypes.label);
        if (algorithmName.label.equals("RSA")) {
            cipher.init(Cipher.ENCRYPT_MODE, publicKey, ivParameterSpec);
        } else {
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivParameterSpec);
        }

        byte[] encrypted = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
        return java.util.Base64.getEncoder()
                .encodeToString(encrypted);
    }

    /**
     * Metodo che verifica se una stringa è in base64 poiche la stringa dopo essere stata criptata viene restituita in base64
     *
     * @param base64String stringa da verificare
     * @return booleano che indica se la stringa è o meno in base64
     */
    private static Boolean isBase64String(String base64String) {
        if (base64String == null || base64String.isEmpty()) {
            return false;
        }

        // Trim the input string to remove leading/trailing whitespaces
        base64String = base64String.trim();

        // Check if length is a multiple of 4
        if (base64String.length() % 4 != 0) {
            return false;
        }

        // Validate using Base64 decoder
        try {
            Base64.getDecoder().decode(base64String);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Metodo che decripta una stringa utilizzando l'algoritmo scelto il fase di inizializzazione della classe
     *
     * @param cipherText stringa criptata
     * @return stringa decriptata
     * @throws Exception errore nella decriptazione
     */
    public String decrypt(String cipherText) throws Exception {
        if (cipherText == null)
            throw new NullPointerException("The parameter cipherText is mandatory");

        if (cipherText.isEmpty())
            throw new NullPointerException("The parameter cipherText is mandatory");

        if (!isBase64String(cipherText))
            throw new Exception("The parameter cipherText is not a base64");

        if (!algorithmTypes.label.toUpperCase().contains(algorithmName.label.toUpperCase()))
            throw new Exception("The algorithm name has to match at the algorithm type");

        Cipher cipher = Cipher.getInstance(algorithmTypes.label);
        if (algorithmName.label.equals("RSA")) {
            cipher.init(Cipher.DECRYPT_MODE, privateKey, ivParameterSpec);
        } else {
            cipher.init(Cipher.DECRYPT_MODE, secretKey, ivParameterSpec);
        }

        byte[] decrypted = cipher.doFinal(java.util.Base64.getDecoder()
                .decode(cipherText));
        return new String(decrypted);
    }

    public void setKeyPassword(String keyPassword) {
        this.keyPassword = keyPassword;
    }

    public void setAlgorithmName(AlgorithmName algorithmName) {
        this.algorithmName = algorithmName;
    }

    public void setAlgorithmTypes(AlgorithmTypes algorithmTypes) {
        this.algorithmTypes = algorithmTypes;
    }

    public void setIvParameterSpec(IvParameterSpec ivParameterSpec) {
        this.ivParameterSpec = ivParameterSpec;
    }

    public void setSecretKey(SecretKey secretKey) {
        this.secretKey = secretKey;
    }

    public void setPrivateKey(PrivateKey privateKey) {
        this.privateKey = privateKey;
    }

    public void setPublicKey(PublicKey publicKey) {
        this.publicKey = publicKey;
    }

    public String getKeyPassword() {
        return keyPassword;
    }

    public AlgorithmName getAlgorithmName() {
        return algorithmName;
    }

    public AlgorithmTypes getAlgorithmTypes() {
        return algorithmTypes;
    }

    public IvParameterSpec getIvParameterSpec() {
        return ivParameterSpec;
    }

    public SecretKey getSecretKey() {
        return secretKey;
    }

    public PrivateKey getPrivateKey() {
        return privateKey;
    }

    public PublicKey getPublicKey() {
        return publicKey;
    }
}