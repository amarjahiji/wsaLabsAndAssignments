# A
## Part a curl commands and observations are saved on [curl-commands.txt](curl-commands.txt) as instructed.

# B
## No observations regarding part B, everythig  worked as expected.

# C
## No observations regarding part C, everythig  worked as expected.The files are attached in the repo as instructed.

# D
## D1)
### Temperature : 17.5, the unit is Celsius.

## D2)
### latitude, longitude, elevation, generationtime_ms, current.temperature_2m, current.wind_speed_10m, timezone, current_units, current.time


## D3)
### the API response from simple current weather metrics to include a complete 24-hour hourly temperature forecast alongside its corresponding units object.

## D4)
### Error code: 400
### Error message: Parameter 'latitude' and 'longitude' must have the same number of elements
### Its useful tells the developer that latitude is missing or doesn't match the number of longitude inputs provided.

# E
## 1)
### The status line tells the client if the request worked, like 200 OK or 404 Not Found. Headers give extra details such as content type, response size, caching rules, and server info before reading the body.
# 2)
### A path parameter identifies one specific resource, for example /posts/1 gets post number 1. A query parameter filters the results, like /posts?userId=1 showing posts from user 1. Paths are used for exact resources, while queries are used for filtering or sorting.
## 3)
### JSONPlaceholder is a test API, so it acts like the post was created but doesn’t permanently save it. With a real API, I would fetch the post using the returned ID or check the database to confirm it was stored.
## 4)
### Open-Meteo uses lightweight JSON over regular HTTP, while SOAP normally uses more verbose XML inside a SOAP envelope. SOAP also has stricter message formats and contracts. One advantage of SOAP is its built-in standards for security and reliable messaging.