UPDATE meal_orders
SET phone = '+91' || phone
WHERE LENGTH(phone) = 10
  AND SUBSTRING(phone, 1, 1) BETWEEN '6' AND '9';