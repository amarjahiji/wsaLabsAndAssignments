"""Quick tester for the library MCP server (no Node.js needed).

Usage:  python test_client.py [url]
Default url: http://localhost:8000/mcp
"""
import asyncio
import sys

from mcp import ClientSession

try:  # name differs between MCP SDK versions
    from mcp.client.streamable_http import streamable_http_client as http_client
except ImportError:
    from mcp.client.streamable_http import streamablehttp_client as http_client

URL = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8000/mcp"
def show(title, result):
    text = result.content[0].text if result.content else ""
    status = "ERROR" if result.isError else "OK"
    print(f"\n[{status}] {title}\n{text[:300]}")


async def main():
    async with http_client(URL) as streams:
        read, write = streams[0], streams[1]
        async with ClientSession(read, write) as session:
            await session.initialize()

            tools = (await session.list_tools()).tools
            print("TOOLS:")
            for t in tools:
                print(f"  - {t.name}: {(t.description or '').splitlines()[0]}")

            resources = (await session.list_resources()).resources
            print("RESOURCES:", [str(r.uri) for r in resources])
            prompts = (await session.list_prompts()).prompts
            print("PROMPTS:", [p.name for p in prompts])

            show("list_books", await session.call_tool("list_books", {}))
            show("get_book 99999 (should be a clean error)",
                 await session.call_tool("get_book", {"book_id": 99999}))


asyncio.run(main())