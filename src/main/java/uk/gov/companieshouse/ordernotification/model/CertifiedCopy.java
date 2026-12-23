package uk.gov.companieshouse.ordernotification.model;

public record CertifiedCopy(String id, String companyNumber, String deliveryMethod, String dateFiled, String type,
                            String description, String fee) {

    public static CertifiedCopyBuilder builder() {
        return new CertifiedCopyBuilder();
    }

    public static class CertifiedCopyBuilder {

        private String id;
        private String companyNumber;
        private String deliveryMethod;
        private String dateFiled;
        private String type;
        private String description;
        private String fee;

        public CertifiedCopyBuilder copy() {
            return new CertifiedCopyBuilder()
                    .withId(id)
                    .withCompanyNumber(companyNumber)
                    .withDeliveryMethod(deliveryMethod)
                    .withDateFiled(dateFiled)
                    .withType(type)
                    .withDescription(description)
                    .withFee(fee);
        }

        public CertifiedCopyBuilder withId(String id) {
            this.id = id;
            return this;
        }

        public CertifiedCopyBuilder withCompanyNumber(String companyNumber) {
            this.companyNumber = companyNumber;
            return this;
        }

        public CertifiedCopyBuilder withDeliveryMethod(String deliveryMethod) {
            this.deliveryMethod = deliveryMethod;
            return this;
        }

        public CertifiedCopyBuilder withDateFiled(String dateFiled) {
            this.dateFiled = dateFiled;
            return this;
        }

        public CertifiedCopyBuilder withType(String type) {
            this.type = type;
            return this;
        }

        public CertifiedCopyBuilder withDescription(String description) {
            this.description = description;
            return this;
        }

        public CertifiedCopyBuilder withFee(String fee) {
            this.fee = fee;
            return this;
        }

        public CertifiedCopy build() {
            return new CertifiedCopy(id, companyNumber, deliveryMethod,
                    dateFiled, type, description, fee);
        }
    }

}
