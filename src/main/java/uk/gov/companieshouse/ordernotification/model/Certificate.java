package uk.gov.companieshouse.ordernotification.model;

public record Certificate(String id, String companyNumber, String certificateType, String deliveryMethod, Integer quantity,
                          String fee) {

    public static CertificateBuilder builder() {
        return new CertificateBuilder();
    }

    public static class CertificateBuilder {

        private String id;
        private String certificateType;
        private String companyNumber;
        private String deliveryMethod;
        private String fee;
        private Integer quantity;

        public CertificateBuilder copy() {
            return new CertificateBuilder()
                    .withId(id)
                    .withCertificateType(certificateType)
                    .withCompanyNumber(companyNumber)
                    .withDeliveryMethod(deliveryMethod)
                    .withFee(fee)
                    .withQuantity(quantity);
        }

        public CertificateBuilder withId(String id) {
            this.id = id;
            return this;
        }

        public CertificateBuilder withCertificateType(String certificateType) {
            this.certificateType = certificateType;
            return this;
        }

        public CertificateBuilder withCompanyNumber(String companyNumber) {
            this.companyNumber = companyNumber;
            return this;
        }

        public CertificateBuilder withDeliveryMethod(String deliveryMethod) {
            this.deliveryMethod = deliveryMethod;
            return this;
        }

        public CertificateBuilder withQuantity(Integer quantity) {
            this.quantity = quantity;
            return this;
        }

        public CertificateBuilder withFee(String fee) {
            this.fee = fee;
            return this;
        }

        public Certificate build() {
            return new Certificate(id, companyNumber, certificateType, deliveryMethod, quantity, fee);
        }
    }

}
