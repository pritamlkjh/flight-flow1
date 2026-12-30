INSERT INTO airlines (code, name, accent_color, cabin_bag_kg, checkin_bag_kg) VALUES
('6E', 'IndiGo', '#3b82f6', 7, 15),
('AI', 'Air India', '#ef4444', 7, 20),
('QP', 'Akasa Air', '#f97316', 7, 15),
('IX', 'Air India Express', '#06b6d4', 7, 15),
('UK', 'Vistara Select', '#8b5cf6', 7, 20);

INSERT INTO airports (code, name, city, state, country, latitude, longitude, aliases, is_international) VALUES
('CCU', 'Netaji Subhas Chandra Bose International', 'Kolkata', 'West Bengal', 'India', 22.6547, 88.4467, 'calcutta dum dum howrah', TRUE),
('DEL', 'Indira Gandhi International', 'New Delhi', 'Delhi', 'India', 28.5562, 77.1000, 'delhi ncr gurgaon noida', TRUE),
('BOM', 'Chhatrapati Shivaji Maharaj International', 'Mumbai', 'Maharashtra', 'India', 19.0896, 72.8656, 'bombay maharashtra', TRUE),
('BLR', 'Kempegowda International', 'Bengaluru', 'Karnataka', 'India', 13.1986, 77.7066, 'bangalore silicon valley', TRUE),
('GOI', 'Goa Dabolim International', 'Goa', 'Goa', 'India', 15.3808, 73.8314, 'panaji baga calangute beach', TRUE),
('HYD', 'Rajiv Gandhi International', 'Hyderabad', 'Telangana', 'India', 17.2403, 78.4294, 'secunderabad charminar', TRUE),
('MAA', 'Chennai International', 'Chennai', 'Tamil Nadu', 'India', 12.9941, 80.1709, 'madras marina', TRUE),
('JAI', 'Jaipur International', 'Jaipur', 'Rajasthan', 'India', 26.8242, 75.8122, 'pink city rajasthan amber', TRUE),
('COK', 'Cochin International', 'Kochi', 'Kerala', 'India', 10.1520, 76.4019, 'cochin kerala fort kochi', TRUE),
('GAU', 'Lokpriya Gopinath Bordoloi International', 'Guwahati', 'Assam', 'India', 26.1061, 91.5859, 'gauhati assam kamakhya northeast', FALSE),
('IXB', 'Bagdogra Airport', 'Siliguri / Darjeeling', 'West Bengal', 'India', 26.6812, 88.3286, 'bagdogra darjeeling sikkim gangtok hills', FALSE),
('IXC', 'Shaheed Bhagat Singh International', 'Chandigarh', 'Punjab', 'India', 30.6735, 76.7885, 'shimla manali himachal', FALSE);

INSERT INTO destinations (airport_code, name, region, vibe_tags, description, avg_daily_budget, best_months, transit_tips, packing_tips, highlights_json) VALUES
('GOI', 'Goa', 'West Coast', 'beaches,nightlife,food,relaxed,friends', 'Golden beaches, Portuguese heritage lanes, beach shacks, and sunset cruises across North and South Goa.', 2800.00, '11,12,1,2,3',
 'Prepaid airport taxi counters operate outside Arrivals (~₹1,200 to Panaji/Calangute). Renting a scooter (₹400/day) is easiest for coastal hops.',
 'Light cottons, sunscreen SPF 50, flip-flops, sunglasses, light evening shirt for beach shacks, and a waterproof phone pouch.',
 '[{"title":"Fort Aguada & Lighthouse","category":"HERITAGE","cost":100,"lat":15.4920,"lng":73.7737,"notes":"Best early morning before crowds."},{"title":"Fontainhas Latin Quarter Walk","category":"HERITAGE","cost":0,"lat":15.4989,"lng":73.8312,"notes":"Pastel Portuguese lanes and bakeries."},{"title":"Baga to Anjuna Sunset Drive","category":"BEACH","cost":400,"lat":15.5733,"lng":73.7413,"notes":"Grab coastal seafood by the cliffs."},{"title":"Chapora Fort Viewpoint","category":"NATURE","cost":0,"lat":15.6061,"lng":73.7366,"notes":"Iconic sunset panorama over Vagator."},{"title":"Goan Thali at Panaji","category":"FOOD","cost":550,"lat":15.4950,"lng":73.8278,"notes":"Try kokum curry and fresh fish fry."},{"title":"Mandovi River Evening Cruise","category":"NIGHTLIFE","cost":600,"lat":15.5030,"lng":73.8330,"notes":"Check departure piers by 5:30 PM."},{"title":"Palolem Quiet Beach Morning","category":"BEACH","cost":300,"lat":15.0100,"lng":74.0232,"notes":"Calm bay ideal for kayaking."}]'),
('JAI', 'Jaipur', 'North / Rajasthan', 'heritage,food,culture,family,photography', 'The Pink City blends sandstone forts, bustling bazaars, royal courtyards, and iconic Rajasthani cuisine.', 2200.00, '10,11,12,1,2,3',
 'App cabs reach Old City in 25–35 minutes (~₹350). Jaipur Metro is fast between Badi Chaupar and Mansarovar.',
 'Breathable fabrics for daytime forts, comfortable walking shoes, a light shawl/jacket for winter evenings, and sunglasses.',
 '[{"title":"Amber Fort Morning Tour","category":"HERITAGE","cost":550,"lat":26.9855,"lng":75.8513,"notes":"Arrive by 8:30 AM for cooler courtyards."},{"title":"Hawa Mahal & Old City Cafes","category":"PHOTOGRAPHY","cost":250,"lat":26.9239,"lng":75.8267,"notes":"Rooftop view across the facade."},{"title":"City Palace & Jantar Mantar","category":"HERITAGE","cost":500,"lat":26.9258,"lng":75.8237,"notes":"Audio guide adds great context."},{"title":"Johari & Bapu Bazaar Walk","category":"SHOPPING","cost":800,"lat":26.9182,"lng":75.8286,"notes":"Block prints, juttis, and silver jewelry."},{"title":"Dal Baati Churma Dinner","category":"FOOD","cost":600,"lat":26.9124,"lng":75.7873,"notes":"Classic Rajasthani platter."},{"title":"Nahargarh Fort Sunset","category":"NATURE","cost":200,"lat":26.9373,"lng":75.8155,"notes":"Sweeping views of the lit Pink City."},{"title":"Patrika Gate Morning Stop","category":"PHOTOGRAPHY","cost":0,"lat":26.8439,"lng":75.8035,"notes":"10 minutes from the airport."}]'),
('DEL', 'New Delhi', 'North India', 'heritage,food,city,shopping,business', 'Mughal monuments, leafy boulevards, legendary street food, modern cafes, and gateway to the Himalayas.', 2400.00, '10,11,12,2,3',
 'Take the Airport Express Metro from T3 directly to New Delhi Station in ~20 mins (₹60). Avoid rush-hour cab surges around Connaught Place.',
 'Comfortable sneakers for metro + monuments, layered jackets in Dec–Jan (foggy mornings), mask/scarf in winter, and power bank.',
 '[{"title":"Humayun''s Tomb & Sunder Nursery","category":"HERITAGE","cost":250,"lat":28.5933,"lng":77.2507,"notes":"Peaceful morning gardens."},{"title":"India Gate & Kartavya Path","category":"CITY","cost":0,"lat":28.6129,"lng":77.2295,"notes":"Pleasant evening stroll."},{"title":"Chandni Chowk Food Trail","category":"FOOD","cost":450,"lat":28.6506,"lng":77.2303,"notes":"Parathe Wali Gali and Old Delhi jalebi."},{"title":"Qutub Minar Complex","category":"HERITAGE","cost":100,"lat":28.5245,"lng":77.1855,"notes":"Best late afternoon light."},{"title":"Hauz Khas Village & Deer Park","category":"NIGHTLIFE","cost":900,"lat":28.5535,"lng":77.1945,"notes":"Lakeside cafes and galleries."},{"title":"Lodhi Art District Walk","category":"CULTURE","cost":0,"lat":28.5877,"lng":77.2238,"notes":"Open-air murals between Lodhi Colony streets."}]'),
('BOM', 'Mumbai', 'West Coast', 'city,food,nightlife,beaches,business', 'Arabian Sea promenades, Art Deco architecture, energetic cafes, coastal street food, and skyline sunsets.', 3200.00, '11,12,1,2',
 'Auto-rickshaws operate in suburbs only; use taxis or Metro Line 3/App cabs in South Mumbai. Plan buffer time for peak traffic.',
 'Humid coastal layers, umbrella June–Sep, comfortable walking shoes for Fort/Colaba, and smart-casual evening wear.',
 '[{"title":"Gateway of India & Colaba Walk","category":"HERITAGE","cost":0,"lat":18.9220,"lng":72.8347,"notes":"Morning light before ferries fill up."},{"title":"Kala Ghoda Art Precinct & Cafes","category":"CULTURE","cost":600,"lat":18.9281,"lng":72.8321,"notes":"Galleries, Irani cafes, and bookshops."},{"title":"Marine Drive Sunset Promenade","category":"CITY","cost":150,"lat":18.9430,"lng":72.8235,"notes":"Iconic Queen''s Necklace view."},{"title":"Juhu Beach Street Food","category":"FOOD","cost":350,"lat":19.0988,"lng":72.8264,"notes":"Pav bhaji and bhel puri at dusk."},{"title":"Bandra Fort & Pali Hill Cafes","category":"NIGHTLIFE","cost":950,"lat":19.0420,"lng":72.8185,"notes":"Great Sea Link photo spot."}]'),
('BLR', 'Bengaluru', 'South India', 'city,food,nightlife,business,relaxed', 'Craft coffee roasters, leafy parks, lively breweries, and India''s tech capital with pleasant weather year-round.', 2600.00, '1,2,3,9,10,11,12',
 'Airport KIA Volvo buses (₹250–₹350) are comfortable and reliable to Indiranagar, MG Road, and Electronic City.',
 'Light hoodie for breezy evenings, walking shoes for Cubbon Park, compact umbrella for sudden showers.',
 '[{"title":"Cubbon Park & Vidhana Soudha","category":"NATURE","cost":0,"lat":12.9763,"lng":77.5929,"notes":"Shady morning walk."},{"title":"MTR / Rameshwaram Breakfast","category":"FOOD","cost":300,"lat":12.9552,"lng":77.5855,"notes":"Crisp benne masala dosa and filter coffee."},{"title":"Lalbagh Botanical Glasshouse","category":"NATURE","cost":100,"lat":12.9507,"lng":77.5848,"notes":"Sprawling lakeside gardens."},{"title":"Indiranagar Cafe & Microbrewery Hop","category":"NIGHTLIFE","cost":1200,"lat":12.9784,"lng":77.6408,"notes":"Walkable 12th Main dining stretch."},{"title":"Bangalore Palace","category":"HERITAGE","cost":250,"lat":12.9988,"lng":77.5921,"notes":"Tudor-style interiors."}]'),
('COK', 'Kochi', 'South / Kerala', 'beaches,heritage,nature,food,relaxed', 'Colonial spice port with Chinese fishing nets, backwater cruises, art biennale cafes, and misty hill gateways.', 2300.00, '10,11,12,1,2,3',
 'Water Metro connects Fort Kochi and Ernakulam cleanly. Prepaid airport taxis take ~60 mins to Fort Kochi.',
 'Cotton clothes, insect repellent for backwaters, light rain shell, hat, and comfortable sandals.',
 '[{"title":"Fort Kochi & Chinese Fishing Nets","category":"HERITAGE","cost":100,"lat":9.9669,"lng":76.2424,"notes":"Golden hour along the waterfront."},{"title":"Jew Town & Mattancherry Palace","category":"CULTURE","cost":200,"lat":9.9577,"lng":76.2593,"notes":"Antique shops and spice warehouses."},{"title":"Kerala Backwater Boat Ride","category":"NATURE","cost":900,"lat":9.4981,"lng":76.3388,"notes":"Serene palm-lined canals."},{"title":"Malabar Seafood & Appam Lunch","category":"FOOD","cost":550,"lat":9.9648,"lng":76.2435,"notes":"Try Karimeen pollichathu."},{"title":"Kathakali Evening Performance","category":"CULTURE","cost":450,"lat":9.9641,"lng":76.2421,"notes":"Arrive early to see makeup prep."}]'),
('IXB', 'Darjeeling & Sikkim Hills', 'East / Himalayas', 'hills,nature,relaxed,photography,food', 'Tea gardens, Himalayan sunrise views, mountain monasteries, and cozy bakery lanes above the clouds.', 2100.00, '3,4,5,10,11,12',
 'Shared Sumos and prepaid taxis leave Bagdogra (IXB) for Darjeeling (~3 hrs, ₹2,500–₹3,500 private cab). Book hill transfers before dusk.',
 'Warm fleece + thermal layers, sturdy grip shoes, lip balm, sunglasses for bright mountain sun, and motion-sickness tablets.',
 '[{"title":"Tiger Hill Sunrise","category":"NATURE","cost":300,"lat":26.9935,"lng":88.2846,"notes":"Start at 4 AM for Kanchenjunga glow."},{"title":"Darjeeling Himalayan Toy Train","category":"HERITAGE","cost":1000,"lat":27.0410,"lng":88.2663,"notes":"Joy ride through Batasia Loop."},{"title":"Happy Valley Tea Estate","category":"CULTURE","cost":250,"lat":27.0521,"lng":88.2533,"notes":"Factory tour and first-flush tasting."},{"title":"Glenary''s & Mall Road Stroll","category":"FOOD","cost":500,"lat":27.0442,"lng":88.2683,"notes":"Hot chocolate and hillside bakery views."},{"title":"Peace Pagoda & Monastery","category":"NATURE","cost":0,"lat":27.0282,"lng":88.2591,"notes":"Calm afternoon views."}]'),
('GAU', 'Guwahati & Shillong Gateway', 'Northeast', 'hills,nature,adventure,culture,food', 'Brahmaputra sunsets, river-island temples, and the scenic climb into Meghalaya''s waterfalls and cloud forests.', 2200.00, '10,11,12,2,3,4',
 'Airport buses and cabs reach Guwahati city in 45 mins; scenic Shillong cabs take ~3 hrs via Umiam Lake.',
 'Quick-dry jackets, trekking sneakers, light woolens for Shillong evenings, and waterproof daypack.',
 '[{"title":"Kamakhya Temple Viewpoint","category":"CULTURE","cost":150,"lat":26.1664,"lng":91.7055,"notes":"Morning darshan recommended."},{"title":"Brahmaputra Sunset Cruise","category":"NATURE","cost":450,"lat":26.1912,"lng":91.7418,"notes":"Board from Machkhowa/Fancy Bazar ghat."},{"title":"Assamese Thali Lunch","category":"FOOD","cost":450,"lat":26.1780,"lng":91.7450,"notes":"Sample traditional herbs and pithas."},{"title":"Umiam Lake Scenic Stop","category":"NATURE","cost":200,"lat":25.6540,"lng":91.8940,"notes":"Emerald reservoir on route to Shillong."} ]'),
('HYD', 'Hyderabad', 'South / Deccan', 'food,heritage,city,business,family', 'Historic Nizami palaces, pearls, iconic biryanis, modern lakeside promenades, and major transit hub.', 2100.00, '10,11,12,1,2',
 'Pushpak Airport Liner buses connect RGIA to key areas every 30 mins (~₹250–₹350).',
 'Light cotton clothing, comfortable shoes for Golconda Fort climb, hat for sunny afternoons.',
 '[{"title":"Charminar & Laad Bazaar","category":"HERITAGE","cost":100,"lat":17.3616,"lng":78.4747,"notes":"Morning light and bangle markets."},{"title":"Golconda Fort & Acoustic Tour","category":"HERITAGE","cost":250,"lat":17.3833,"lng":78.4011,"notes":"Carry water for the summit walk."},{"title":"Hyderabadi Dum Biryani Dinner","category":"FOOD","cost":550,"lat":17.4065,"lng":78.4772,"notes":"Pair with Irani chai and Osmania biscuits."},{"title":"Hussain Sagar Lake & Necklace Road","category":"CITY","cost":200,"lat":17.4239,"lng":78.4738,"notes":"Evening breeze and boat views."}]'),
('MAA', 'Chennai', 'South Coast', 'heritage,food,beaches,culture,business', 'Filter-coffee culture, Dravidian temples, breezy sunrise shores, and gateway to Mahabalipuram.', 2100.00, '11,12,1,2',
 'Chennai Metro directly connects the airport to Central, Egmore, and Guindy smoothly.',
 'Very breathable cottons, sandals, sunglasses, and sun protection.',
 '[{"title":"Marina Beach Sunrise Walk","category":"BEACH","cost":0,"lat":13.0500,"lng":80.2824,"notes":"Coolest before 7:30 AM."},{"title":"Kapaleeshwarar Temple & Mylapore","category":"HERITAGE","cost":100,"lat":13.0339,"lng":80.2699,"notes":"Rich heritage lanes and snack shops."},{"title":"Tiffin Breakfast & Filter Coffee","category":"FOOD","cost":250,"lat":13.0405,"lng":80.2500,"notes":"Idli, pongal, and degree coffee."},{"title":"Mahabalipuram Shore Temple Day Trip","category":"HERITAGE","cost":600,"lat":12.6165,"lng":80.1993,"notes":"Scenic ECR coastal drive."} ]'),
('CCU', 'Kolkata', 'East India', 'culture,food,heritage,city,photography', 'Historic trams, colonial courtyards, literary coffee houses, Hooghly riverfronts, and legendary sweets.', 1800.00, '10,11,12,1,2',
 'Yellow taxis and app cabs run 24/7; airport to Park Street takes ~40 mins off-peak.',
 'Light cotton layers, comfy walking shoes for North Kolkata lanes, and a light shawl in Dec–Jan.',
 '[{"title":"Victoria Memorial Gardens","category":"HERITAGE","cost":100,"lat":22.5448,"lng":88.3426,"notes":"Stroll the marble complex at dusk."},{"title":"College Street & Indian Coffee House","category":"CULTURE","cost":250,"lat":22.5762,"lng":88.3636,"notes":"Iconic book market and adda spot."},{"title":"Prinsep Ghat & Howrah Bridge View","category":"PHOTOGRAPHY","cost":150,"lat":22.5562,"lng":88.3316,"notes":"Sunset boat ride on the Hooghly."},{"title":"Park Street Food & Rosogolla Stop","category":"FOOD","cost":550,"lat":22.5535,"lng":88.3515,"notes":"Kathi rolls, phuchka, and mishti doi."}]'),
('IXC', 'Chandigarh & Himachal', 'North / Hills', 'hills,nature,city,clean,friends', 'Planned modernist gardens, Sukhna Lake, and fast road access into Kasauli and Shimla.', 2400.00, '2,3,4,9,10,11',
 'App cabs reach Sector 17 in ~25 mins. Himalayan buses leave ISBT-43 hourly.',
 'Light layers in autumn/spring, warm woolens for winter hill trips, walking shoes.',
 '[{"title":"Rock Garden Sculptures","category":"CULTURE","cost":50,"lat":30.7525,"lng":76.8101,"notes":"Allow 90 minutes to explore."},{"title":"Sukhna Lake Morning Walk","category":"NATURE","cost":150,"lat":30.7421,"lng":76.8188,"notes":"Boating and Shivalik backdrop."},{"title":"Sector 17 Plaza & Cafe Dinner","category":"FOOD","cost":550,"lat":30.7415,"lng":76.7795,"notes":"Heart of the city."},{"title":"Timber Trail / Kasauli Excursion","category":"HILLS","cost":900,"lat":30.8980,"lng":76.9647,"notes":"90-minute scenic drive uphill."}]');

-- Seed 20 rich active flight deals anchored relative to NOW() so they never go stale!
INSERT INTO flight_deals (
    flight_number, airline_code, departure_code, arrival_code, departure_city, arrival_city,
    departure_time, arrival_time, duration_minutes, stops, layover_airport, aircraft_type, cabin_class,
    cabin_bag_kg, checkin_bag_kg, original_price, price, total_seats, available_seats,
    status, dynamic_pricing_enabled, min_dynamic_price, max_dynamic_price, expiry_time, cancellation_policy_code, ai_summary
) VALUES
('6E-214', '6E', 'CCU', 'DEL', 'Kolkata', 'New Delhi', NOW() + INTERVAL '3 days 2 hours', NOW() + INTERVAL '3 days 4 hours 25 minutes', 145, 0, NULL, 'Airbus A320neo', 'ECONOMY', 7, 15, 6800, 4199, 30, 24, 'LIVE', TRUE, 3799, 6499, NOW() + INTERVAL '2 days', 'FLEX_STD', '38% below standard CCU-DEL fare with non-stop morning departure.'),
('AI-762', 'AI', 'CCU', 'DEL', 'Kolkata', 'New Delhi', NOW() + INTERVAL '4 days 9 hours', NOW() + INTERVAL '4 days 11 hours 35 minutes', 155, 0, NULL, 'Airbus A321neo', 'ECONOMY', 7, 20, 7400, 4899, 30, 18, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '3 days', 'FLEX_PLUS', 'Extra 20kg checked baggage included — ideal for longer stays.'),
('QP-1305', 'QP', 'CCU', 'BLR', 'Kolkata', 'Bengaluru', NOW() + INTERVAL '2 days 6 hours', NOW() + INTERVAL '2 days 8 hours 45 minutes', 165, 0, NULL, 'Boeing 737 MAX', 'ECONOMY', 7, 15, 6500, 3899, 30, 7, 'LIVE', TRUE, 3599, 5999, NOW() + INTERVAL '18 hours', 'FLEX_STD', 'Lowest fare this week on CCU-BLR; only 7 seats left.'),
('6E-558', '6E', 'CCU', 'GOI', 'Kolkata', 'Goa', NOW() + INTERVAL '5 days 1 hour', NOW() + INTERVAL '5 days 5 hours 15 minutes', 255, 1, 'HYD', 'Airbus A320neo', 'ECONOMY', 7, 15, 8900, 5299, 30, 15, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '4 days', 'FLEX_STD', 'Peak-season beach escape priced 40% below typical peak fare.'),
('IX-1182', 'IX', 'CCU', 'HYD', 'Kolkata', 'Hyderabad', NOW() + INTERVAL '3 days 1 hour', NOW() + INTERVAL '3 days 3 hours 10 minutes', 130, 0, NULL, 'Boeing 737 MAX', 'ECONOMY', 7, 15, 5600, 3199, 30, 22, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '2 days 12 hours', 'SAVER', 'Quick direct hop — doubles as a great hub connection south.'),
('6E-612', '6E', 'HYD', 'GOI', 'Hyderabad', 'Goa', NOW() + INTERVAL '3 days 5 hours', NOW() + INTERVAL '3 days 6 hours 25 minutes', 85, 0, NULL, 'Airbus A320neo', 'ECONOMY', 7, 15, 4200, 2299, 30, 19, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '2 days 10 hours', 'SAVER', 'Short coastal jump pairing smoothly with CCU-HYD.'),
('UK-884', 'UK', 'CCU', 'BOM', 'Kolkata', 'Mumbai', NOW() + INTERVAL '6 days 4 hours', NOW() + INTERVAL '6 days 6 hours 50 minutes', 170, 0, NULL, 'Airbus A321neo', 'PREMIUM_ECONOMY', 7, 20, 10500, 6699, 24, 11, 'LIVE', TRUE, 5999, 9800, NOW() + INTERVAL '5 days', 'FLEX_PLUS', 'Premium Economy value deal with 20kg baggage and priority feel.'),
('6E-409', '6E', 'CCU', 'IXB', 'Kolkata', 'Siliguri / Darjeeling', NOW() + INTERVAL '4 days 0 hours', NOW() + INTERVAL '4 days 1 hour 15 minutes', 75, 0, NULL, 'Airbus A320neo', 'ECONOMY', 7, 15, 4500, 2699, 30, 9, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '3 days 12 hours', 'FLEX_STD', 'Fastest gateway to Darjeeling & Sikkim hills under ₹2,700.'),
('QP-1410', 'QP', 'CCU', 'GAU', 'Kolkata', 'Guwahati', NOW() + INTERVAL '2 days 3 hours', NOW() + INTERVAL '2 days 4 hours 25 minutes', 85, 0, NULL, 'Boeing 737 MAX', 'ECONOMY', 7, 15, 4100, 2499, 30, 16, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '36 hours', 'SAVER', 'Steal under ₹2,500 for Northeast & Shillong weekend escapes.'),
('AI-402', 'AI', 'CCU', 'JAI', 'Kolkata', 'Jaipur', NOW() + INTERVAL '7 days 3 hours', NOW() + INTERVAL '7 days 5 hours 45 minutes', 165, 0, NULL, 'Airbus A320neo', 'ECONOMY', 7, 20, 7200, 4499, 30, 20, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '6 days', 'FLEX_PLUS', 'Direct Pink City heritage weekend deal with generous baggage.'),
('6E-721', '6E', 'CCU', 'COK', 'Kolkata', 'Kochi', NOW() + INTERVAL '8 days 2 hours', NOW() + INTERVAL '8 days 6 hours 5 minutes', 245, 1, 'MAA', 'Airbus A320neo', 'ECONOMY', 7, 15, 8400, 4999, 30, 14, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '6 days 12 hours', 'FLEX_STD', 'Kerala backwaters steal under ₹5,000 for winter travel.'),
('IX-1622', 'IX', 'CCU', 'MAA', 'Kolkata', 'Chennai', NOW() + INTERVAL '3 days 8 hours', NOW() + INTERVAL '3 days 10 hours 25 minutes', 145, 0, NULL, 'Boeing 737 MAX', 'ECONOMY', 7, 15, 5800, 3499, 30, 21, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '2 days 20 hours', 'SAVER', 'Direct evening hop to Chennai with flexible seat choices.'),
('6E-301', '6E', 'DEL', 'GOI', 'New Delhi', 'Goa', NOW() + INTERVAL '5 days 2 hours', NOW() + INTERVAL '5 days 4 hours 40 minutes', 160, 0, NULL, 'Airbus A320neo', 'ECONOMY', 7, 15, 7900, 4799, 30, 6, 'LIVE', TRUE, 4299, 7499, NOW() + INTERVAL '14 hours', 'FLEX_STD', 'Hot NCR-Goa flash drop; selling fast with only 6 seats left.'),
('QP-1122', 'QP', 'DEL', 'BLR', 'New Delhi', 'Bengaluru', NOW() + INTERVAL '4 days 5 hours', NOW() + INTERVAL '4 days 7 hours 50 minutes', 170, 0, NULL, 'Boeing 737 MAX', 'ECONOMY', 7, 15, 7600, 4399, 30, 17, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '3 days 18 hours', 'FLEX_STD', 'Direct tech-corridor deal with strong on-time score.'),
('AI-605', 'AI', 'BOM', 'GOI', 'Mumbai', 'Goa', NOW() + INTERVAL '2 days 4 hours', NOW() + INTERVAL '2 days 5 hours 15 minutes', 75, 0, NULL, 'Airbus A320neo', 'ECONOMY', 7, 20, 4400, 2599, 30, 13, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '30 hours', 'FLEX_PLUS', 'Quick 75-minute Mumbai-to-Goa beach getaway.'),
('6E-845', '6E', 'BOM', 'JAI', 'Mumbai', 'Jaipur', NOW() + INTERVAL '6 days 1 hour', NOW() + INTERVAL '6 days 3 hours 0 minutes', 120, 0, NULL, 'Airbus A320neo', 'ECONOMY', 7, 15, 6200, 3699, 30, 20, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '5 days', 'FLEX_STD', 'Direct Pink City escape at 40% below usual fare.'),
('UK-950', 'UK', 'DEL', 'BOM', 'New Delhi', 'Mumbai', NOW() + INTERVAL '3 days 7 hours', NOW() + INTERVAL '3 days 9 hours 15 minutes', 135, 0, NULL, 'Airbus A321neo', 'BUSINESS', 10, 30, 19500, 12999, 12, 5, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '2 days 6 hours', 'FLEX_PLUS', 'Rare Business Cabin deal on India''s busiest trunk route.'),
('6E-914', '6E', 'BLR', 'COK', 'Bengaluru', 'Kochi', NOW() + INTERVAL '4 days 2 hours', NOW() + INTERVAL '4 days 3 hours 15 minutes', 75, 0, NULL, 'Airbus A320neo', 'ECONOMY', 7, 15, 3900, 2199, 30, 23, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '3 days 22 hours', 'SAVER', 'Quick southern escape to Fort Kochi under ₹2,200.'),
('QP-1709', 'QP', 'CCU', 'IXC', 'Kolkata', 'Chandigarh', NOW() + INTERVAL '9 days 4 hours', NOW() + INTERVAL '9 days 6 hours 50 minutes', 170, 0, NULL, 'Boeing 737 MAX', 'ECONOMY', 7, 15, 7600, 4699, 30, 15, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '8 days', 'FLEX_STD', 'Direct Himachal gateway deal with clean morning arrival.'),
('AI-771', 'AI', 'DEL', 'CCU', 'New Delhi', 'Kolkata', NOW() + INTERVAL '10 days 6 hours', NOW() + INTERVAL '10 days 8 hours 20 minutes', 140, 0, NULL, 'Airbus A320neo', 'ECONOMY', 7, 20, 6900, 4299, 30, 26, 'LIVE', FALSE, NULL, NULL, NOW() + INTERVAL '9 days', 'FLEX_PLUS', 'Convenient return fare with 20kg checked baggage.');

-- Historical price points for route medians / sparklines / True-Deal badges
INSERT INTO deal_price_history (deal_id, route_key, price, reason, recorded_at) VALUES
(1, 'CCU-DEL', 5900, 'BASELINE', NOW() - INTERVAL '30 days'),
(1, 'CCU-DEL', 5400, 'MARKET_SHIFT', NOW() - INTERVAL '21 days'),
(1, 'CCU-DEL', 6100, 'WEEKEND_PEAK', NOW() - INTERVAL '14 days'),
(1, 'CCU-DEL', 4950, 'PROMO_DROP', NOW() - INTERVAL '7 days'),
(1, 'CCU-DEL', 4199, 'INITIAL_DEAL', NOW() - INTERVAL '1 hour'),
(3, 'CCU-BLR', 5800, 'BASELINE', NOW() - INTERVAL '30 days'),
(3, 'CCU-BLR', 5200, 'MARKET_SHIFT', NOW() - INTERVAL '18 days'),
(3, 'CCU-BLR', 4700, 'MIDWEEK_DIP', NOW() - INTERVAL '9 days'),
(3, 'CCU-BLR', 3899, 'INITIAL_DEAL', NOW() - INTERVAL '1 hour'),
(4, 'CCU-GOI', 7900, 'BASELINE', NOW() - INTERVAL '28 days'),
(4, 'CCU-GOI', 7200, 'PEAK_SEASON', NOW() - INTERVAL '15 days'),
(4, 'CCU-GOI', 6400, 'EARLY_SALE', NOW() - INTERVAL '6 days'),
(4, 'CCU-GOI', 5299, 'INITIAL_DEAL', NOW() - INTERVAL '1 hour'),
(8, 'CCU-IXB', 4200, 'BASELINE', NOW() - INTERVAL '25 days'),
(8, 'CCU-IXB', 3800, 'MARKET_SHIFT', NOW() - INTERVAL '12 days'),
(8, 'CCU-IXB', 2699, 'INITIAL_DEAL', NOW() - INTERVAL '1 hour'),
(9, 'CCU-GAU', 3900, 'BASELINE', NOW() - INTERVAL '22 days'),
(9, 'CCU-GAU', 3300, 'MARKET_SHIFT', NOW() - INTERVAL '10 days'),
(9, 'CCU-GAU', 2499, 'INITIAL_DEAL', NOW() - INTERVAL '1 hour'),
(10, 'CCU-JAI', 6600, 'BASELINE', NOW() - INTERVAL '24 days'),
(10, 'CCU-JAI', 5900, 'MARKET_SHIFT', NOW() - INTERVAL '11 days'),
(10, 'CCU-JAI', 4499, 'INITIAL_DEAL', NOW() - INTERVAL '1 hour'),
(13, 'DEL-GOI', 7100, 'BASELINE', NOW() - INTERVAL '26 days'),
(13, 'DEL-GOI', 6500, 'MARKET_SHIFT', NOW() - INTERVAL '14 days'),
(13, 'DEL-GOI', 4799, 'INITIAL_DEAL', NOW() - INTERVAL '1 hour'),
(15, 'BOM-GOI', 3900, 'BASELINE', NOW() - INTERVAL '20 days'),
(15, 'BOM-GOI', 3400, 'MARKET_SHIFT', NOW() - INTERVAL '8 days'),
(15, 'BOM-GOI', 2599, 'INITIAL_DEAL', NOW() - INTERVAL '1 hour');

-- Seed promo codes (including a Card-BIN demo offer)
INSERT INTO promo_codes (code, description, discount_type, discount_value, max_discount, min_order_amount, bank_bin_prefix, max_uses, active, expires_at) VALUES
('FLOW10', '10% off up to ₹750 on any booking above ₹2,500', 'PERCENT', 10.00, 750.00, 2500.00, NULL, 500, TRUE, NOW() + INTERVAL '180 days'),
('FIRST500', 'Flat ₹500 off for bookings above ₹3,500', 'FLAT', 500.00, 500.00, 3500.00, NULL, 250, TRUE, NOW() + INTERVAL '180 days'),
('HDFC12', '12% off up to ₹1,000 using HDFC test BIN (411111)', 'PERCENT', 12.00, 1000.00, 4000.00, '411111', 200, TRUE, NOW() + INTERVAL '120 days');

-- Seed RAG policy chunks for grounded copilot answers with citations
INSERT INTO policy_chunks (source_doc, section_ref, title, content) VALUES
('FlightFlow Fare Rules', '§2.1', 'Saver Fare Cancellation & Refunds', 'SAVER fares cancelled 7+ days before departure receive a 70% base-fare refund (or +5% bonus if credited to FlightFlow Wallet). Between 24 hours and 7 days, refund is 40%. Within 24 hours of departure, base fare is non-refundable except statutory airport taxes.'),
('FlightFlow Fare Rules', '§2.2', 'Standard Flex (FLEX_STD) Cancellation', 'FLEX_STD fares cancelled 7+ days before departure receive a 90% refund. Between 24 hours and 7 days, refund is 65%. Within 24 hours of departure, refund is 20%. Wallet credit refunds add a 5% bonus instantly.'),
('FlightFlow Fare Rules', '§2.3', 'Flex Plus (FLEX_PLUS) Cancellation', 'FLEX_PLUS fares cancelled 24+ hours before departure receive a 95% refund with free date-change support requests. Within 24 hours, refund is 50%.'),
('FlightFlow Baggage Policy', '§3.1', 'Cabin & Check-In Baggage Limits', 'Standard domestic Economy allows 7 kg cabin baggage (55x35x25 cm) plus 15 kg check-in baggage (20 kg on Air India and Vistara Select). Business cabin allows 10 kg cabin + 30 kg check-in. Extra baggage can be pre-booked in 5 kg, 10 kg, or 15 kg packs at discounted rates.'),
('FlightFlow Baggage Policy', '§3.2', 'Restricted Items & Power Banks', 'Power banks, spare lithium batteries, and laptops must always be carried inside cabin baggage and are strictly prohibited in check-in luggage. Liquids in cabin bags should stay within standard security limits.'),
('FlightFlow Special Fares', '§4.1', 'Student, Senior Citizen & Armed Forces Discounts', 'Students receive up to 5% off base fare, Senior Citizens (60+) receive up to 8% off, and Armed Forces personnel receive up to 10% off on eligible deals. A valid physical or DigiLocker ID is required during airport check-in.'),
('FlightFlow Travel Protection', '§5.1', 'Delay Protection Payout', 'When optional Delay Insurance is selected at checkout and your flight status flips to DELAYED (>3h), travelers can claim an instant ₹1,500 FlightFlow Wallet payout directly from My Bookings.');

-- Seed feature flags
INSERT INTO feature_flags (flag_key, enabled, description) VALUES
('dynamic_pricing', TRUE, 'Allow automatic seat-demand pricing adjustments on flagged deals'),
('ai_copilot', TRUE, 'Enable FlightFlow RAG Copilot assistant widget'),
('nl_search', TRUE, 'Enable natural-language flight search bar'),
('itinerary_maker', TRUE, 'Enable Flight-Aware Travel Itinerary Planner'),
('connecting_routes', TRUE, 'Include 1-stop stitched connecting deals in search');
