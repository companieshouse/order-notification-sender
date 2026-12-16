package uk.gov.companieshouse.ordernotification.model;

public record MissingImageDelivery(String id, String dateFiled, String type, String description, String companyNumber,
                                   String fee) {

    public static MissingImageDeliveryBuilder builder() {
        return new MissingImageDeliveryBuilder();
    }

    public static class MissingImageDeliveryBuilder {

        private String id;
        private String dateFiled;
        private String type;
        private String description;
        private String companyNumber;
        private String fee;

        public MissingImageDeliveryBuilder withId(String id) {
            this.id = id;
            return this;
        }

        public MissingImageDeliveryBuilder withDateFiled(String dateFiled) {
            this.dateFiled = dateFiled;
            return this;
        }

        public MissingImageDeliveryBuilder withType(String type) {
            this.type = type;
            return this;
        }

        public MissingImageDeliveryBuilder withDescription(String description) {
            this.description = description;
            return this;
        }

        public MissingImageDeliveryBuilder withCompanyNumber(String companyNumber) {
            this.companyNumber = companyNumber;
            return this;
        }

        public MissingImageDeliveryBuilder withFee(String fee) {
            this.fee = fee;
            return this;
        }

        public MissingImageDelivery build() {
            return new MissingImageDelivery(id, dateFiled, type, description, companyNumber, fee);
        }
    }

}
