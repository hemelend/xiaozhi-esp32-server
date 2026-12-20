package xiaozhi.common.utils;

import org.bouncycastle.asn1.gm.GMNamedCurves;
import org.bouncycastle.asn1.x9.X9ECParameters;
import org.bouncycastle.crypto.engines.SM2Engine;
import org.bouncycastle.crypto.params.ECDomainParameters;
import org.bouncycastle.crypto.params.ECPrivateKeyParameters;
import org.bouncycastle.crypto.params.ECPublicKeyParameters;
import org.bouncycastle.crypto.params.ParametersWithRandom;
import org.bouncycastle.jcajce.provider.asymmetric.ec.BCECPrivateKey;
import org.bouncycastle.jcajce.provider.asymmetric.ec.BCECPublicKey;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.math.ec.ECPoint;
import org.bouncycastle.util.encoders.Hex;

import java.math.BigInteger;
import java.security.*;
import java.security.spec.ECGenParameterSpec;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * SM2Encryption Tool Class(Hexadecimal format,withchancheng-archive-serviceProject alignment)
 */
public class SM2Utils {

    /**
     * Public Key Constant
     */
    public static final String KEY_PUBLIC_KEY = "publickey";
    /**
     * Private key returns constant
     */
    public static final String KEY_PRIVATE_KEY = "privatekey";

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    /**
     * SM2Encryption algorithm
     *
     * @param publicKey Hexadecimal public key
     * @param data      Express Data
     * @return Hexadecimal Secret
     */
    public static String encrypt(String publicKey, String data) {
        try {
            // Get one.SM2Curve parameters
            X9ECParameters sm2ECParameters = GMNamedCurves.getByName("sm2p256v1");
            // ConstructECCAlgorithm parameter,Curve Square,Ellipse CurveGPoints,Large integerN
            ECDomainParameters domainParameters = new ECDomainParameters(sm2ECParameters.getCurve(), sm2ECParameters.getG(), sm2ECParameters.getN());
            //Extract public key points
            ECPoint pukPoint = sm2ECParameters.getCurve().decodePoint(Hex.decode(publicKey));
            // In front of the public key02Or...03Means compression public key,04Uncompressed public key, 04Time,We can get rid of the front.04
            ECPublicKeyParameters publicKeyParameters = new ECPublicKeyParameters(pukPoint, domainParameters);

            SM2Engine sm2Engine = new SM2Engine(SM2Engine.Mode.C1C3C2);
            // Settingssm2Synchronising folder
            sm2Engine.init(true, new ParametersWithRandom(publicKeyParameters, new SecureRandom()));

            byte[] in = data.getBytes(StandardCharsets.UTF_8);
            byte[] arrayOfBytes = sm2Engine.processBlock(in, 0, in.length);
            return Hex.toHexString(arrayOfBytes);
        } catch (Exception e) {
            throw new RuntimeException("SM2Encryption failed", e);
        }
    }

    /**
     * SM2Decryption algorithm
     *
     * @param privateKey Hexadecimal private key
     * @param cipherData Hexadecimal Secret Data
     * @return Express
     */
    public static String decrypt(String privateKey, String cipherData) {
        try {
            // UseBCCuga decryption04Start,Not in front of the intel.04Add
            if (!cipherData.startsWith("04")) {
                cipherData = "04" + cipherData;
            }
            byte[] cipherDataByte = Hex.decode(cipherData);
            BigInteger privateKeyD = new BigInteger(privateKey, 16);
            //Get one.SM2Curve parameters
            X9ECParameters sm2ECParameters = GMNamedCurves.getByName("sm2p256v1");
            //ConstructdomainParameters
            ECDomainParameters domainParameters = new ECDomainParameters(sm2ECParameters.getCurve(), sm2ECParameters.getG(), sm2ECParameters.getN());
            ECPrivateKeyParameters privateKeyParameters = new ECPrivateKeyParameters(privateKeyD, domainParameters);

            SM2Engine sm2Engine = new SM2Engine(SM2Engine.Mode.C1C3C2);
            // Settingssm2For Decryption Mode
            sm2Engine.init(false, privateKeyParameters);

            byte[] arrayOfBytes = sm2Engine.processBlock(cipherDataByte, 0, cipherDataByte.length);
            return new String(arrayOfBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("SM2Decryption failed", e);
        }
    }

    /**
     * Generate key pair
     */
    public static Map<String, String> createKey() {
        try {
            ECGenParameterSpec sm2Spec = new ECGenParameterSpec("sm2p256v1");
            // Get an elliptical curve type key pair generator
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("EC", new BouncyCastleProvider());
            // UseSM2Arguments Initialisation Generator
            kpg.initialize(sm2Spec);
            // Get Key Matches
            KeyPair keyPair = kpg.generateKeyPair();
            PublicKey publicKey = keyPair.getPublic();
            BCECPublicKey p = (BCECPublicKey) publicKey;
            PrivateKey privateKey = keyPair.getPrivate();
            BCECPrivateKey s = (BCECPrivateKey) privateKey;

            Map<String, String> result = new HashMap<>();
            result.put(KEY_PUBLIC_KEY, Hex.toHexString(p.getQ().getEncoded(false)));
            result.put(KEY_PRIVATE_KEY, Hex.toHexString(s.getD().toByteArray()));
            return result;
        } catch (Exception e) {
            throw new RuntimeException("GenerateSM2keyYeah.Failed", e);
        }
    }


}
