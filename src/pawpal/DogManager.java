package pawpal;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.util.ArrayList;


public class DogManager {
    private final MongoCollection<Document> collection;

    public DogManager() {
        MongoDatabase db = MongoDBConnection.getDatabase();
        this.collection = db.getCollection("psi");
    }

    public void addInitialDogsIfNeeded() {
        if (collection.countDocuments() == 0) {
            addDog(new Dog("Rex", 3, "Mješanac", Dog.STATUS_U_SKLONISTU, "Srednji"));
            addDog(new Dog("Luna", 2, "Labrador", Dog.STATUS_U_SKLONISTU, "Srednji"));
            addDog(new Dog("Boris", 7, "Mješanac", Dog.STATUS_U_SKLONISTU, "Srednji"));
            addDog(new Dog("Zara", 1, "Husky", Dog.STATUS_U_SKLONISTU, "Srednji"));
        }
    }

    public void addDog(Dog dog) {
        collection.insertOne(dog.toDocument());
    }

    public ArrayList<Dog> getAllDogs() {
        ArrayList<Dog> list = new ArrayList<>();
        try (MongoCursor<Document> cursor = collection.find()
                .sort(new Document("name", 1)).iterator()) {
            while (cursor.hasNext()) {
                list.add(Dog.fromDocument(cursor.next()));
            }
        }
        return list;
    }

    public boolean updateDog(Dog dog) {
        UpdateResult result = collection.updateOne(
                Filters.eq("_id", new ObjectId(dog.getId())),
                Updates.combine(
                        Updates.set("name", dog.getName()),
                        Updates.set("age", dog.getAge()),
                        Updates.set("breed", dog.getBreed()),
                        Updates.set("status", dog.getStatus()),
                        Updates.set("size", dog.getSize())
                )
        );
        boolean found = result.getMatchedCount() > 0;
        return found;
    }

    public boolean deleteDog(Dog dog) {
        DeleteResult result = collection.deleteOne(Filters.eq("_id", new ObjectId(dog.getId())));
        boolean deleted = result.getDeletedCount() > 0;
        return deleted;
    }
    public boolean adoptDog(Dog dog) {
        UpdateResult result = collection.updateOne(
                Filters.eq("_id", new ObjectId(dog.getId())),
                Updates.set("status", Dog.STATUS_UDOMLJEN)
        );
        boolean found = result.getMatchedCount() > 0;
        return found;
    }
}