package vn.toan.hotel.common.error;


public class ResourceNotFoundException extends RuntimeException {
    private final String resource;

    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " id= " + id + " không tồn tại");
        this.resource = resource;
    }

    public String getResource() {
        return resource;
    }
}
