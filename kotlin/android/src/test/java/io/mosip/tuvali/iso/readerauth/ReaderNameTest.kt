package io.mosip.tuvali.iso.readerauth

import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.cert.X509Certificate
import java.util.Date
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x500.X500NameBuilder
import org.bouncycastle.asn1.x500.style.BCStyle
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderNameTest {

  @Test
  fun `commonNameOf returns the common name of a subject with one attribute per RDN`() {
    // C=IN, CN=Reader
    val subject = X500NameBuilder(BCStyle.INSTANCE)
      .addRDN(BCStyle.C, "IN")
      .addRDN(BCStyle.CN, "Reader")
      .build()

    val name = commonNameOf(selfSignedCertificate(subject))

    assertEquals("Reader", name)
  }

  @Test
  fun `commonNameOf returns the common name when it shares a multi-valued RDN with another attribute`() {
    // CN=Reader+OU=A
    val subject = X500NameBuilder(BCStyle.INSTANCE)
      .addMultiValuedRDN(arrayOf(BCStyle.CN, BCStyle.OU), arrayOf("Reader", "A"))
      .build()

    val name = commonNameOf(selfSignedCertificate(subject))

    assertEquals("Reader", name)
  }

  private fun selfSignedCertificate(subject: X500Name): X509Certificate {
    val keyPair = KeyPairGenerator.getInstance("EC").apply { initialize(256) }.generateKeyPair()
    val now = System.currentTimeMillis()
    val holder = JcaX509v3CertificateBuilder(
      subject, BigInteger.ONE, Date(now - 60_000), Date(now + 60_000), subject, keyPair.public,
    ).build(JcaContentSignerBuilder("SHA256withECDSA").build(keyPair.private))
    return JcaX509CertificateConverter().getCertificate(holder)
  }
}
