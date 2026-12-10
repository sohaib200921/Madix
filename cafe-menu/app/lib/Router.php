<?php
declare(strict_types=1);

final class Router
{
    private array $routes = [];

    public function add(string $method, string $pattern, callable $handler): void
    {
        // {id}, {uid} ... match digits only; other parameters match one path segment.
        $regex = '#^' . preg_replace_callback('#\{(\w+)\}#', static fn ($m) => '(?P<' . $m[1] . '>'
            . (preg_match('/id$/', $m[1]) ? '\d{1,18}' : '[^/]+') . ')', $pattern) . '$#u';
        $this->routes[] = [$method, $regex, $handler];
    }

    public function get(string $p, callable $h): void { $this->add('GET', $p, $h); }
    public function post(string $p, callable $h): void { $this->add('POST', $p, $h); }
    public function put(string $p, callable $h): void { $this->add('PUT', $p, $h); }
    public function patch(string $p, callable $h): void { $this->add('PATCH', $p, $h); }
    public function delete(string $p, callable $h): void { $this->add('DELETE', $p, $h); }

    /** Returns true when a route handled the request. */
    public function dispatch(string $method, string $path): bool
    {
        if ($method === 'HEAD') {
            $method = 'GET';
        }
        $allowed = false;
        foreach ($this->routes as [$m, $regex, $handler]) {
            if (!preg_match($regex, $path, $mm)) {
                continue;
            }
            $allowed = true;
            if ($m !== $method) {
                continue;
            }
            $args = [];
            foreach ($mm as $k => $v) {
                if (is_string($k)) {
                    $args[$k] = ctype_digit($v) ? (int) $v : $v;
                }
            }
            $handler($args);
            return true;
        }
        if ($allowed) {
            throw new HttpError('Method not allowed', 405);
        }
        return false;
    }
}
