const { Client } = require('pg');
const { faker } = require('@faker-js/faker');
const crypto = require('crypto');
const bcrypt = require('bcryptjs');

const client = new Client({
  connectionString: process.env.DATABASE_URL ||
    `postgresql://${process.env.DB_USER || 'postgres'}:${process.env.DB_PASSWORD || ''}@${process.env.DB_HOST || 'localhost'}:${process.env.DB_PORT || 5432}/${process.env.DB_NAME || 'sAir'}`
});

async function seed() {
  await client.connect();
  console.log("Connected to PostgreSQL");

  try {
    const uuid = () => crypto.randomUUID();
    const now = new Date().toISOString();
    const defaultPasswordHash = bcrypt.hashSync('password123', 10);

    console.log("Adding to existing data (no deletion)...");


    console.log("Generating Airports...");
    const airports = [];

    const staticAirports = [
      { iata: 'JFK', name: 'John F. Kennedy International Airport', city: 'New York', country: 'USA' },
      { iata: 'LHR', name: 'London Heathrow Airport', city: 'London', country: 'UK' },
      { iata: 'DXB', name: 'Dubai International Airport', city: 'Dubai', country: 'UAE' },
      { iata: 'CDG', name: 'Charles de Gaulle Airport', city: 'Paris', country: 'France' },
      { iata: 'LAX', name: 'Los Angeles International Airport', city: 'Los Angeles', country: 'USA' }
    ];

    for (const apt of staticAirports) {
      const res = await client.query(`
        INSERT INTO airports (iata_code, icao_code, name, city, country, latitude, longitude, landing_fee, created_at, updated_at)
        VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10)
        ON CONFLICT (iata_code) DO NOTHING
        RETURNING iata_code;
      `, [
        apt.iata, apt.iata + 'X', apt.name, apt.city, apt.country,
        faker.location.latitude(), faker.location.longitude(), faker.commerce.price({ min: 500, max: 2000 }),
        now, now
      ]);
      if (res.rows[0]) airports.push(res.rows[0].iata_code);
    }

    for (let i = 0; i < 15; i++) {
      const iata = faker.airline.airport().iataCode;
      const res = await client.query(`
        INSERT INTO airports (iata_code, icao_code, name, city, country, latitude, longitude, landing_fee, created_at, updated_at)
        VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10)
        ON CONFLICT (iata_code) DO NOTHING
        RETURNING iata_code;
      `, [
        iata,
        faker.string.alpha(4).toUpperCase(),
        faker.airline.airport().name,
        faker.location.city(),
        faker.location.country(),
        faker.location.latitude(),
        faker.location.longitude(),
        faker.commerce.price({ min: 500, max: 2000 }),
        now, now
      ]);
      if (res.rows[0]) airports.push(res.rows[0].iata_code);
    }

    console.log("Generating Aircrafts...");
    const aircrafts = [];
    const statuses = ['AVAILABLE', 'MAINTENANCE', 'IN_FLIGHT'];
    const realJetImages = [
      'https://images.unsplash.com/photo-1540962351504-03099e0a754b?q=80&w=1000&auto=format&fit=crop',
      'https://images.unsplash.com/photo-1590492873420-56f87425f187?q=80&w=1000&auto=format&fit=crop',
      'https://images.unsplash.com/photo-1605281317010-fe5ffe798166?q=80&w=1000&auto=format&fit=crop',
      'https://images.unsplash.com/photo-1583375836263-225e36d4003d?q=80&w=1000&auto=format&fit=crop',
      'https://images.unsplash.com/photo-1563821731671-5582f6eaf72e?q=80&w=1000&auto=format&fit=crop'
    ];

    for (let i = 0; i < 12; i++) {
      const id = uuid();
      await client.query(`
        INSERT INTO aircrafts (id, tail_number, model, passenger_capacity, range_nautical_miles, hourly_rate, current_airport_iata, image_url, status, created_at, updated_at)
        VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11)
      `, [
        id,
        faker.airline.airplane().iataTypeCode + '-' + faker.string.numeric(3),
        faker.airline.airplane().name,
        faker.number.int({ min: 4, max: 20 }),
        faker.number.int({ min: 1000, max: 6000 }),
        faker.commerce.price({ min: 2000, max: 15000 }),
        faker.helpers.arrayElement(airports),
        faker.helpers.arrayElement(realJetImages),
        faker.helpers.arrayElement(statuses),
        now, now
      ]);
      aircrafts.push(id);
    }

    console.log("Generating Pricing Rules...");
    for (let i = 0; i < 10; i++) {
      await client.query(`
        INSERT INTO pricing_rules (id, name, rule_type, conditions, multiplier, is_active, created_at, updated_at)
        VALUES ($1, $2, $3, $4, $5, $6, $7, $8)
      `, [
        uuid(),
        faker.commerce.productName() + ' Rule',
        faker.helpers.arrayElement(['GLOBAL_MULTIPLIER', 'REGIONAL_SURGE']),
        'Condition ' + i,
        faker.number.float({ min: 0.8, max: 1.5 }),
        true,
        now, now
      ]);
    }

    console.log("Generating Passenger Profiles...");
    const profiles = [];
    for (let i = 0; i < 15; i++) {
      const id = uuid();
      await client.query(`
        INSERT INTO passenger_profiles (id, date_of_birth, gender, passport_number, passport_expiry_date, nationality, created_at, updated_at)
        VALUES ($1, $2, $3, $4, $5, $6, $7, $8)
      `, [
        id,
        faker.date.birthdate(),
        faker.person.sex(),
        faker.string.alphanumeric(9).toUpperCase(),
        faker.date.future(),
        faker.location.country(),
        now, now
      ]);
      
      await client.query(`
        INSERT INTO passenger_preferences (profile_id, preference) VALUES ($1, $2)
      `, [id, faker.helpers.arrayElement(['Vegan', 'Window Seat', 'Extra Luggage'])]);

      profiles.push(id);
    }

    console.log("Generating Users...");
    const users = [];
    const roles = ['PASSENGER', 'AGENT', 'OPERATIONS', 'ADMIN'];
    const loyalties = ['NONE', 'SILVER', 'GOLD', 'PLATINUM'];

    console.log("\n--- TEST USER ACCOUNTS ---");
    const staticUsers = [
      { email: 'admin@skyelite.com', role: 'ADMIN', first: 'Admin', last: 'User' },
      { email: 'ops@skyelite.com', role: 'OPERATIONS', first: 'Ops', last: 'User' },
      { email: 'agent@skyelite.com', role: 'AGENT', first: 'Agent', last: 'User' },
      { email: 'passenger@skyelite.com', role: 'PASSENGER', first: 'Passenger', last: 'User' }
    ];

    for (let i = 0; i < staticUsers.length; i++) {
      const su = staticUsers[i];
      const id = uuid();
      try {
        await client.query(`
          INSERT INTO users (id, first_name, last_name, email, password_hash, phone_number, role, loyalty_status, passenger_profile_id, created_at, updated_at)
          VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11)
        `, [
          id, su.first, su.last, su.email, defaultPasswordHash, faker.phone.number(), su.role, 'NONE', profiles[i], now, now
        ]);
        users.push(id);
        console.log(`Role: ${su.role} | Email: ${su.email} | Password: password123`);
      } catch (err) {
        // If email already exists, just fetch the existing ID
        const res = await client.query(`SELECT id FROM users WHERE email = $1`, [su.email]);
        if (res.rows[0]) users.push(res.rows[0].id);
        console.log(`Role: ${su.role} | Email: ${su.email} | Password: password123 (Already Exists)`);
      }
    }
    console.log("--------------------------\n");

    for (let i = 0; i < 15; i++) {
      const id = uuid();
      const email = faker.internet.email();
      const role = faker.helpers.arrayElement(roles);
      await client.query(`
        INSERT INTO users (id, first_name, last_name, email, password_hash, phone_number, role, loyalty_status, passenger_profile_id, created_at, updated_at)
        VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11)
      `, [
        id,
        faker.person.firstName(),
        faker.person.lastName(),
        email,
        defaultPasswordHash, // real bcrypt hash for 'password123'
        faker.phone.number(),
        role,
        faker.helpers.arrayElement(loyalties),
        profiles[i + staticUsers.length],
        now, now
      ]);
      if (i < 5) console.log(`Role: ${role} | Email: ${email} | Password: password123`);
      users.push(id);
    }
    console.log("--------------------------\n");

    console.log("Generating Flights...");
    const flights = [];
    const flightTypes = ['CHARTER', 'EMPTY_LEG', 'MAINTENANCE'];
    const flightStatuses = ['SCHEDULED', 'EN_ROUTE', 'LANDED', 'CANCELLED'];

    const staticFlightRoutes = [
      ['JFK', 'LHR'],
      ['LHR', 'DXB'],
      ['DXB', 'CDG'],
      ['CDG', 'JFK'],
      ['LAX', 'JFK'],
      ['LHR', 'LAX']
    ];

    for (const route of staticFlightRoutes) {
      const id = uuid();
      await client.query(`
        INSERT INTO flights (id, aircraft_id, departure_airport_iata, arrival_airport_iata, scheduled_departure, scheduled_arrival, actual_departure, actual_arrival, flight_type, flight_number, economy_price, premium_economy_price, business_price, first_class_price, status, created_at, updated_at)
        VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14, $15, $16, $17)
      `, [
        id,
        faker.helpers.arrayElement(aircrafts),
        route[0],
        route[1],
        faker.date.future(),
        faker.date.future(),
        null, null,
        'CHARTER',
        'SE' + faker.number.int({ min: 100, max: 999 }),
        faker.commerce.price({ min: 500, max: 1500 }),
        faker.commerce.price({ min: 1500, max: 3000 }),
        faker.commerce.price({ min: 3000, max: 6000 }),
        faker.commerce.price({ min: 6000, max: 12000 }),
        'SCHEDULED',
        now, now
      ]);
      flights.push(id);
    }

    for (let i = 0; i < 15; i++) {
      const id = uuid();
      const isPastFlight = i < 5; // Make the first 5 flights in the past
      await client.query(`
        INSERT INTO flights (id, aircraft_id, departure_airport_iata, arrival_airport_iata, scheduled_departure, scheduled_arrival, actual_departure, actual_arrival, flight_type, flight_number, economy_price, premium_economy_price, business_price, first_class_price, status, created_at, updated_at)
        VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14, $15, $16, $17)
      `, [
        id,
        faker.helpers.arrayElement(aircrafts),
        faker.helpers.arrayElement(airports),
        faker.helpers.arrayElement(airports),
        isPastFlight ? faker.date.recent({ days: 30 }) : faker.date.future(),
        isPastFlight ? faker.date.recent({ days: 28 }) : faker.date.future(),
        isPastFlight ? faker.date.recent({ days: 30 }) : null,
        isPastFlight ? faker.date.recent({ days: 28 }) : null,
        faker.helpers.arrayElement(flightTypes),
        'SE' + faker.number.int({ min: 100, max: 999 }),
        faker.commerce.price({ min: 500, max: 1500 }),
        faker.commerce.price({ min: 1500, max: 3000 }),
        faker.commerce.price({ min: 3000, max: 6000 }),
        faker.commerce.price({ min: 6000, max: 12000 }),
        isPastFlight ? 'LANDED' : faker.helpers.arrayElement(flightStatuses),
        now, now
      ]);
      
      await client.query(`
        INSERT INTO flight_amenities (flight_id, amenity) VALUES ($1, $2)
      `, [id, faker.helpers.arrayElement(['Wi-Fi', 'Premium Catering', 'Lie-flat seats'])]);

      flights.push(id);
    }

    console.log("Generating Charter Bookings...");
    const bookings = [];
    const bookingStatuses = ['PENDING_PAYMENT', 'CONFIRMED', 'COMPLETED', 'CANCELLED'];
    
    // Explicitly create bookings for the test passenger (users[3] is passenger@skyelite.com)
    const testPassengerId = users[3];
    const testPassengerBookingsCount = 6;
    
    // Split flights into past and future based on the logic we just added
    const pastFlightsArray = flights.slice(6, 11); // The 5 flights we explicitly set to be in the past
    const futureFlightsArray = flights.slice(0, 6).concat(flights.slice(11, 21));

    for (let i = 0; i < testPassengerBookingsCount; i++) {
      const id = uuid();
      const isPast = i < 3; // 3 past flights, 3 future flights
      const assignedFlightId = isPast ? faker.helpers.arrayElement(pastFlightsArray) : faker.helpers.arrayElement(futureFlightsArray);

      await client.query(`
        INSERT INTO charter_bookings (id, booking_reference, passenger_id, flight_id, agent_id, booking_date, special_requests, cabin_class, total_amount, status, created_at, updated_at)
        VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12)
      `, [
        id,
        faker.string.alphanumeric(8).toUpperCase(),
        testPassengerId,
        assignedFlightId,
        faker.helpers.arrayElement(users),
        faker.date.recent(),
        'Test Booking for Passenger',
        faker.helpers.arrayElement(['ECONOMY', 'FIRST_CLASS']),
        faker.commerce.price({ min: 5000, max: 50000 }),
        isPast ? 'COMPLETED' : 'CONFIRMED',
        now, now
      ]);
      bookings.push(id);
    }

    // Random bookings for other users
    for (let i = 0; i < 15; i++) {
      const id = uuid();
      await client.query(`
        INSERT INTO charter_bookings (id, booking_reference, passenger_id, flight_id, agent_id, booking_date, special_requests, cabin_class, total_amount, status, created_at, updated_at)
        VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12)
      `, [
        id,
        faker.string.alphanumeric(8).toUpperCase(),
        faker.helpers.arrayElement(users),
        faker.helpers.arrayElement(flights),
        faker.helpers.arrayElement(users),
        faker.date.recent(),
        'None',
        faker.helpers.arrayElement(['ECONOMY', 'FIRST_CLASS']),
        faker.commerce.price({ min: 5000, max: 50000 }),
        faker.helpers.arrayElement(bookingStatuses),
        now, now
      ]);
      bookings.push(id);
    }

    console.log("Generating Payments...");
    const payments = [];
    const payMethods = ['CREDIT_CARD', 'BANK_TRANSFER'];
    const payStatuses = ['SUCCESS', 'FAILED', 'REFUNDED', 'PENDING'];
    for (let i = 0; i < 15; i++) {
      const id = uuid();
      await client.query(`
        INSERT INTO payments (id, booking_id, amount, payment_date, payment_method, transaction_reference, status, created_at, updated_at)
        VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9)
      `, [
        id,
        faker.helpers.arrayElement(bookings),
        faker.commerce.price({ min: 5000, max: 50000 }),
        faker.date.recent(),
        faker.helpers.arrayElement(payMethods),
        faker.string.uuid(),
        faker.helpers.arrayElement(payStatuses),
        now, now
      ]);
      payments.push(id);
    }

    console.log("Generating Refund Requests...");
    const refundPriorities = ['HIGH', 'MEDIUM', 'LOW'];
    const refundStatuses = ['PENDING', 'APPROVED', 'REJECTED'];
    for (let i = 0; i < 10; i++) {
      await client.query(`
        INSERT INTO refund_requests (id, passenger_id, booking_id, amount, reason, priority, status, created_at, updated_at)
        VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9)
      `, [
        uuid(),
        faker.helpers.arrayElement(users),
        faker.helpers.arrayElement(bookings),
        faker.commerce.price({ min: 500, max: 5000 }),
        faker.lorem.sentence(),
        faker.helpers.arrayElement(refundPriorities),
        faker.helpers.arrayElement(refundStatuses),
        now, now
      ]);
    }

    console.log("Generating Maintenance Logs...");
    for (let i = 0; i < 10; i++) {
      await client.query(`
        INSERT INTO maintenance_logs (id, aircraft_id, description, start_date, end_date, cost, created_at, updated_at)
        VALUES ($1, $2, $3, $4, $5, $6, $7, $8)
      `, [
        uuid(),
        faker.helpers.arrayElement(aircrafts),
        faker.lorem.paragraph(),
        faker.date.recent(),
        faker.date.recent(),
        faker.commerce.price({ min: 1000, max: 20000 }),
        now, now
      ]);
    }

    console.log("✅ Seed complete! Successfully inserted 10+ records into all tables.");

  } catch (error) {
    console.error("❌ Seeding failed:", error);
  } finally {
    await client.end();
  }
}

seed();
