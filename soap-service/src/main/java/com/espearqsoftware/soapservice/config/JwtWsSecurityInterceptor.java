package com.espearqsoftware.soapservice.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.ws.context.MessageContext;
import org.springframework.ws.server.EndpointInterceptor;
import org.springframework.ws.soap.SoapHeaderElement;
import org.springframework.ws.soap.server.SoapEndpointInterceptor;
import org.springframework.ws.soap.saaj.SaajSoapMessage;
import javax.xml.namespace.QName;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

@Component
@Slf4j
public class JwtWsSecurityInterceptor implements SoapEndpointInterceptor {

    private PublicKey publicKey;

    @Override
    public boolean handleRequest(MessageContext messageContext, Object endpoint) throws Exception {
        log.debug("Intercepting SOAP request for JWT validation");

        try {
            String token = extractToken(messageContext);

            if (token == null || token.isEmpty()) {
                log.error("JWT token not found in SOAP header");
                throw new SecurityException("Authentication required. Please provide JWT token in SOAP header");
            }

            validateTokenAndSetAuthentication(token);
            log.debug("JWT validated successfully");
            return true;

        } catch (Exception e) {
            log.error("JWT validation failed: {}", e.getMessage());
            throw new SecurityException("Invalid JWT token: " + e.getMessage());
        }
    }

    @Override
    public boolean handleResponse(MessageContext messageContext, Object endpoint) throws Exception {
        return true;
    }

    @Override
    public boolean handleFault(MessageContext messageContext, Object endpoint) throws Exception {
        return true;
    }

    @Override
    public void afterCompletion(MessageContext messageContext, Object endpoint, Exception ex) throws Exception {
        SecurityContextHolder.clearContext();
    }

    @Override
    public boolean understands(SoapHeaderElement header) {
        QName authHeaderName = new QName("http://espearqsoftware.com/schemas", "Authentication");
        return authHeaderName.equals(header.getName());
    }

    // ============ Private Methods ============

    private String extractToken(MessageContext messageContext) {
        if (messageContext.getRequest() instanceof SaajSoapMessage) {
            SaajSoapMessage soapMessage = (SaajSoapMessage) messageContext.getRequest();
            Iterator<?> headerIterator = soapMessage.getSoapHeader().examineAllHeaderElements();

            while (headerIterator.hasNext()) {
                Object headerElement = headerIterator.next();
                if (headerElement instanceof SoapHeaderElement) {
                    SoapHeaderElement header = (SoapHeaderElement) headerElement;
                    QName authHeaderName = new QName("http://espearqsoftware.com/schemas", "Authentication");

                    if (authHeaderName.equals(header.getName())) {
                        String headerText = header.getText();
                        if (headerText != null && headerText.startsWith("Bearer ")) {
                            return headerText.substring(7);
                        }
                        return headerText;
                    }
                }
            }
        }

        log.warn("JWT token not found in SOAP header");
        return null;
    }

    private void validateTokenAndSetAuthentication(String token) throws Exception {
        if (publicKey == null) {
            publicKey = loadPublicKey();
        }

        Claims claims = Jwts.parserBuilder()
            .setSigningKey(publicKey)
            .build()
            .parseClaimsJws(token)
            .getBody();

        String username = claims.getSubject();
        String role = claims.get("realm_access.roles", String.class);

        if (role == null) {
            role = "ROLE_USER";
        }

        List<SimpleGrantedAuthority> authorities = Collections.singletonList(
            new SimpleGrantedAuthority(role)
        );

        UsernamePasswordAuthenticationToken authentication = 
            new UsernamePasswordAuthenticationToken(username, null, authorities);

        SecurityContextHolder.getContext().setAuthentication(authentication);
        log.info("Authentication set for user: {}", username);
    }

    private PublicKey loadPublicKey() throws Exception {
        try {
            org.springframework.core.io.Resource resource = 
                new org.springframework.core.io.ClassPathResource("public-key.pem");
            
            String pemContent = new String(resource.getInputStream().readAllBytes());
            
            // Check if it's a certificate or a public key
            if (pemContent.contains("BEGIN CERTIFICATE")) {
                // Extract certificate
                String certContent = pemContent
                    .replace("-----BEGIN CERTIFICATE-----", "")
                    .replace("-----END CERTIFICATE-----", "")
                    .replaceAll("\\s", "");
                
                byte[] certBytes = Base64.getDecoder().decode(certContent);
                java.security.cert.CertificateFactory cf = 
                    java.security.cert.CertificateFactory.getInstance("X.509");
                java.security.cert.X509Certificate cert = 
                    (java.security.cert.X509Certificate) cf.generateCertificate(
                        new java.io.ByteArrayInputStream(certBytes));
                
                return cert.getPublicKey();
            } else {
                // Extract public key
                String keyContent = pemContent
                    .replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replaceAll("\\s", "");
                
                byte[] keyBytes = Base64.getDecoder().decode(keyContent);
                X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
                KeyFactory kf = KeyFactory.getInstance("RSA");
                return kf.generatePublic(spec);
            }
        } catch (Exception e) {
            log.error("Failed to load public key from classpath", e);
            throw new Exception("Failed to load public key", e);
        }
    }
}
