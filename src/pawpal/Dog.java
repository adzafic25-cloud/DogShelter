package pawpal;

import org.bson.Document;
import org.bson.types.ObjectId;


public class Dog {
    public static final String STATUS_U_SKLONISTU = "U skloništu";
    public static final String STATUS_UDOMLJEN = "Udomljen";
    public static final String STATUS_NA_LIJECENJU = "Na liječenju";

    public static final String[] STATUSES = {
            STATUS_U_SKLONISTU, STATUS_UDOMLJEN, STATUS_NA_LIJECENJU
    };
    public static final String[] SIZES = {"Mali", "Srednji", "Veliki"};

    private String id;
    private String name;
    private int age;
    private String breed;
    private String status;
    private String size;

    public Dog(String name, int age, String breed, String status, String size) {
        this(null, name, age, breed, status, size);
    }

    public Dog(String id, String name, int age, String breed, String status, String size) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.breed = breed;
        this.status = status;
        this.size = size;
    }

    public Document toDocument() {
        return new Document("name", name)
                .append("age", age)
                .append("breed", breed)
                .append("status", status)
                .append("size", size);
    }

    public static Dog fromDocument(Document d) {
        ObjectId objectId = d.getObjectId("_id");
        return new Dog(
                objectId == null ? null : objectId.toHexString(),
                d.getString("name"),
                d.getInteger("age", 0),
                d.getString("breed"),
                d.getString("status"),
                d.getString("size")
        );
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getAge() { return age; }
    public String getBreed() { return breed; }
    public String getStatus() { return status; }
    public String getSize() { return size; }

    @Override
    public String toString() {
        return name + " (" + age + ", " + breed + ", " + status + ", " + size + ")";
    }
}
