package uk.gov.companieshouse.ordernotification.model;

public record DeliveryDetails(String addressLine1, String addressLine2, String country, String locality, String poBox,
                              String postalCode, String region, String forename, String surname, String companyName) {

    public static DeliveryDetailsBuilder builder() {
        return new DeliveryDetailsBuilder();
    }

    public static class DeliveryDetailsBuilder {

        private String addressLine1;
        private String addressLine2;
        private String country;
        private String locality;
        private String poBox;
        private String postalCode;
        private String region;
        private String forename;
        private String surname;
        private String companyName;

        public DeliveryDetailsBuilder withAddressLine1(String addressLine1) {
            this.addressLine1 = addressLine1;
            return this;
        }

        public DeliveryDetailsBuilder withAddressLine2(String addressLine2) {
            this.addressLine2 = addressLine2;
            return this;
        }

        public DeliveryDetailsBuilder withCountry(String country) {
            this.country = country;
            return this;
        }

        public DeliveryDetailsBuilder withLocality(String locality) {
            this.locality = locality;
            return this;
        }

        public DeliveryDetailsBuilder withPoBox(String poBox) {
            this.poBox = poBox;
            return this;
        }

        public DeliveryDetailsBuilder withPostalCode(String postalCode) {
            this.postalCode = postalCode;
            return this;
        }

        public DeliveryDetailsBuilder withRegion(String region) {
            this.region = region;
            return this;
        }

        public DeliveryDetailsBuilder withForename(String forename) {
            this.forename = forename;
            return this;
        }

        public DeliveryDetailsBuilder withSurname(String surname) {
            this.surname = surname;
            return this;
        }

        public DeliveryDetailsBuilder withCompanyName(String companyName) {
            this.companyName = companyName;
            return this;
        }

        public DeliveryDetails build() {
            return new DeliveryDetails(addressLine1, addressLine2, country, locality, poBox,
                    postalCode, region, forename, surname, companyName);
        }
    }

}
