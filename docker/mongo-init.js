db.getSiblingDB("nutrilens").createUser({
    user: "nutriuser",
    pwd: process.env.MONGO_APP_PASSWORD,
    roles: [{role: "readWrite", db: "nutrilens"}]
});
