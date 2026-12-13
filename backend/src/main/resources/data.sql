INSERT INTO recipes (id,name,english_name,description,base_price,available,iced_allowed,version,monthly_sales,color)
SELECT 'americano','美式咖啡','AMERICANO','纯粹浓缩，清醒一整天',1200,TRUE,TRUE,1,268,'#d7b793' WHERE NOT EXISTS (SELECT 1 FROM recipes WHERE id='americano');
INSERT INTO recipes (id,name,english_name,description,base_price,available,iced_allowed,version,monthly_sales,color)
SELECT 'latte','拿铁','CAFFÈ LATTE','浓缩与绵密牛奶的温柔相遇',1600,TRUE,TRUE,1,412,'#d5b698' WHERE NOT EXISTS (SELECT 1 FROM recipes WHERE id='latte');
INSERT INTO recipes (id,name,english_name,description,base_price,available,iced_allowed,version,monthly_sales,color)
SELECT 'cappuccino','卡布奇诺','CAPPUCCINO','丰盈奶泡，轻盈一口',1600,TRUE,TRUE,1,233,'#c6a480' WHERE NOT EXISTS (SELECT 1 FROM recipes WHERE id='cappuccino');
INSERT INTO recipes (id,name,english_name,description,base_price,available,iced_allowed,version,monthly_sales,color)
SELECT 'mocha','摩卡','MOCHA','可可香气与咖啡的双重浓郁',1800,TRUE,TRUE,1,186,'#aa8267' WHERE NOT EXISTS (SELECT 1 FROM recipes WHERE id='mocha');
INSERT INTO recipes (id,name,english_name,description,base_price,available,iced_allowed,version,monthly_sales,color)
SELECT 'chocolate','热巧克力','HOT CHOCOLATE','暖暖可可，治愈此刻',1500,TRUE,FALSE,1,91,'#937360' WHERE NOT EXISTS (SELECT 1 FROM recipes WHERE id='chocolate');
INSERT INTO recipes (id,name,english_name,description,base_price,available,iced_allowed,version,monthly_sales,color)
SELECT 'tea-latte','红茶拿铁','TEA LATTE','醇香红茶与鲜奶',1400,FALSE,TRUE,1,128,'#b6aa99' WHERE NOT EXISTS (SELECT 1 FROM recipes WHERE id='tea-latte');
INSERT INTO recipe_options (id,category,label,description,price,sort_order)
SELECT 'medium','SIZE','中杯','350 ml',0,1 WHERE NOT EXISTS (SELECT 1 FROM recipe_options WHERE id='medium');
INSERT INTO recipe_options (id,category,label,description,price,sort_order)
SELECT 'large','SIZE','大杯','450 ml',200,2 WHERE NOT EXISTS (SELECT 1 FROM recipe_options WHERE id='large');
INSERT INTO recipe_options (id,category,label,description,price,sort_order)
SELECT 'espresso','EXTRA','浓缩','多一份意式浓缩',300,3 WHERE NOT EXISTS (SELECT 1 FROM recipe_options WHERE id='espresso');
INSERT INTO recipe_options (id,category,label,description,price,sort_order)
SELECT 'oat','EXTRA','燕麦奶','替换为燕麦奶',300,4 WHERE NOT EXISTS (SELECT 1 FROM recipe_options WHERE id='oat');
INSERT INTO recipe_options (id,category,label,description,price,sort_order)
SELECT 'vanilla','EXTRA','香草糖浆','约 10 ml',200,5 WHERE NOT EXISTS (SELECT 1 FROM recipe_options WHERE id='vanilla');
INSERT INTO recipe_options (id,category,label,description,price,sort_order)
SELECT 'cream','EXTRA','奶油','顶层绵密奶油',200,6 WHERE NOT EXISTS (SELECT 1 FROM recipe_options WHERE id='cream');
