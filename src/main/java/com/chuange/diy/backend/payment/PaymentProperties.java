package com.chuange.diy.backend.payment;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.payment")
public class PaymentProperties {

    private String provider = "MOCK";
    private String currency = "USD";
    private String frontendBaseUrl = "http://localhost:5173";
    private String backendBaseUrl = "http://localhost:8080";
    private LianLian lianlian = new LianLian();

    public static class LianLian {
        private String env = "sandbox";
        private String baseUrl = "https://test-gpapi.lianlianpay.com";
        private String sdkUrl = "https://gacashier.lianlianpay-inc.com/sandbox2/llpay.min.js";
        private String merchantId = "";
        private String subMerchantId = "";
        private String merchantPrivateKey = "";
        private String lianlianPublicKey = "";

        public String getEnv() {
            return env;
        }

        public void setEnv(String env) {
            this.env = env;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getSdkUrl() {
            return sdkUrl;
        }

        public void setSdkUrl(String sdkUrl) {
            this.sdkUrl = sdkUrl;
        }

        public String getMerchantId() {
            return merchantId;
        }

        public void setMerchantId(String merchantId) {
            this.merchantId = merchantId;
        }

        public String getSubMerchantId() {
            return subMerchantId;
        }

        public void setSubMerchantId(String subMerchantId) {
            this.subMerchantId = subMerchantId;
        }

        public String getMerchantPrivateKey() {
            return merchantPrivateKey;
        }

        public void setMerchantPrivateKey(String merchantPrivateKey) {
            this.merchantPrivateKey = merchantPrivateKey;
        }

        public String getLianlianPublicKey() {
            return lianlianPublicKey;
        }

        public void setLianlianPublicKey(String lianlianPublicKey) {
            this.lianlianPublicKey = lianlianPublicKey;
        }
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getFrontendBaseUrl() {
        return frontendBaseUrl;
    }

    public void setFrontendBaseUrl(String frontendBaseUrl) {
        this.frontendBaseUrl = frontendBaseUrl;
    }

    public String getBackendBaseUrl() {
        return backendBaseUrl;
    }

    public void setBackendBaseUrl(String backendBaseUrl) {
        this.backendBaseUrl = backendBaseUrl;
    }

    public LianLian getLianlian() {
        return lianlian;
    }

    public void setLianlian(LianLian lianlian) {
        this.lianlian = lianlian;
    }
}
