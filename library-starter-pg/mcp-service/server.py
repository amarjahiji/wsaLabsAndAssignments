import json
import os

import httpx

import logging

logging.getLogger("mcp.server.streamable_http").setLevel(logging.CRITICAL)

from mcp.server.fastmcp import FastMCP

CATALOG_URL = os.getenv("CATALOG_URL", "http://localhost:5001")
USER_URL = os.getenv("USER_URL", "http://localhost:5002")
ORDER_URL = os.getenv("ORDER_URL", "http://localhost:5003")

mcp = FastMCP(
    "online-library",
    host="0.0.0.0",
    port=int(os.getenv("MCP_PORT", "8000")),
)


async def call_api(method: str, url: str, **kwargs):
    """Call one of our REST services and return the parsed JSON.
    Errors are converted into short, safe messages for the AI client."""
    try:
        async with httpx.AsyncClient(timeout=10) as client:
            response = await client.request(method, url, **kwargs)
            response.raise_for_status()
            return response.json()
    except httpx.HTTPStatusError as e:
        code = e.response.status_code
        if code == 404:
            raise ValueError("Not found. Check the id and try again.")
        if code in (400, 422):
            raise ValueError("The service rejected the input as invalid.")
        raise ValueError(f"The service returned an error (HTTP {code}).")
    except httpx.RequestError:
        raise ValueError("The service is currently unreachable.")


# ---------- TOOLS, you can define your own tools here ----------

@mcp.tool()
async def list_books() -> list:
    """List all books in the library catalog."""
    return await call_api("GET", f"{CATALOG_URL}/catalog")


@mcp.tool()
async def get_book(book_id: int) -> dict:
    """Get the details of one book by its numeric id."""
    return await call_api("GET", f"{CATALOG_URL}/catalog/{book_id}")


@mcp.tool()
async def get_user(user_id: str) -> dict:
    """Get a user profile by user id."""
    return await call_api("GET", f"{USER_URL}/users/{user_id}")


@mcp.tool()
async def list_orders(user_id: str | None = None) -> list:
    """List book orders. If user_id is given, only that user's orders."""
    params = {"user_id": user_id} if user_id else None
    return await call_api("GET", f"{ORDER_URL}/orders", params=params)


@mcp.tool()
async def create_order(user_id: str, book_id: int, quantity: int = 1) -> dict:
    """Place an order for a book on behalf of a user.
    Only call this when the user has clearly asked to place the order."""
    if quantity < 1 or quantity > 5:
        raise ValueError("quantity must be between 1 and 5.")
    body = {"user_id": user_id, "book_id": book_id, "quantity": quantity}
    return await call_api("POST", f"{ORDER_URL}/orders", json=body)


@mcp.tool()
async def place_checked_order(user_id: str, book_id: int, quantity: int = 1) -> dict:
    """Place an order, but first check that the user and the book exist.
    Only call this when the user has clearly asked to place the order."""
    if quantity < 1 or quantity > 5:
        raise ValueError("quantity must be between 1 and 5.")

    # Step 1: ask the user service. A missing user raises an error and stops here.
    user = await call_api("GET", f"{USER_URL}/users/{user_id}")

    # Step 2: ask the catalog service. A missing book raises an error and stops here.
    book = await call_api("GET", f"{CATALOG_URL}/catalog/{book_id}")

    # Step 3: both exist, so create the order.
    body = {"user_id": user_id, "book_id": book_id, "quantity": quantity}
    order = await call_api("POST", f"{ORDER_URL}/orders", json=body)

    return {"order": order, "user": user["name"], "book": book["title"]}


@mcp.tool()
async def find_top_books(limit: int = 3) -> list:
    """List the most ordered books, most popular first (default: top 3)."""
    if limit < 1 or limit > 10:
        raise ValueError("limit must be between 1 and 10.")
    orders = await call_api("GET", f"{ORDER_URL}/orders")
    if not orders:
        raise ValueError("There are no orders yet.")

    # Step 1: add up the quantity ordered for each book id.
    totals = {}
    for order in orders:
        totals[order["book_id"]] = totals.get(order["book_id"], 0) + order["quantity"]

    # Step 2: sort book ids by total (highest first) and keep the top ones.
    top_ids = sorted(totals, key=totals.get, reverse=True)[:limit]

    # Step 3: get each book's details from the catalog.
    result = []
    for book_id in top_ids:
        book = await call_api("GET", f"{CATALOG_URL}/catalog/{book_id}")
        result.append({"title": book["title"], "author": book["author"],
                       "copies_ordered": totals[book_id]})
    return result


@mcp.tool()
async def create_user(name: str) -> dict:
    """Create a new library user from just a name.
    The email is generated from the name (e.g. 'Dana Lee' -> dana.lee@example.com).
    Only call this when the user has clearly asked to create the user."""
    name = name.strip()
    if not name or len(name) > 100:
        raise ValueError("name must be between 1 and 100 characters.")
    slug = ".".join("".join(c for c in part if c.isalnum()) for part in name.lower().split())
    if not slug.replace(".", ""):
        raise ValueError("name must contain letters or digits.")
    body = {"name": name, "email": f"{slug}@example.com"}
    return await call_api("POST", f"{USER_URL}/users", json=body)


@mcp.tool()
async def search_books(query: str) -> list:
    """Search the catalog by title or author (case-insensitive, partial match)."""
    if not query.strip():
        raise ValueError("query must not be empty.")
    return await call_api("GET", f"{CATALOG_URL}/catalog", params={"q": query.strip()})


# ---------- RESOURCE ----------

@mcp.resource("library://catalog/books")
async def catalog_snapshot() -> str:
    """Read-only snapshot of the whole catalog, as JSON text."""
    books = await call_api("GET", f"{CATALOG_URL}/catalog")
    return json.dumps(books, indent=2)


# ---------- PROMPT ----------

@mcp.prompt()
def recommend_books(user_id: str) -> str:
    """Reusable prompt: recommend books for a given user."""
    return (
        f"Look up the user with id {user_id} and their previous orders. "
        "Then list the catalog and recommend three books they have not "
        "ordered yet. Explain each recommendation in one sentence. "
        "Do not place any order."
    )


if __name__ == "__main__":
    transport = os.getenv("MCP_TRANSPORT", "stdio")  # stdio | streamable-http
    mcp.run(transport=transport)