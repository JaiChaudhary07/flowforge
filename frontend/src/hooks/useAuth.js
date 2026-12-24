import { useCallback, useEffect, useState } from "react";
import { fetchMe, login as loginApi, register as registerApi } from "../api/authApi";
import { getToken, setToken } from "../api/client";

export function useAuth() {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const token = getToken();
    if (!token) {
      setLoading(false);
      return;
    }
    fetchMe()
      .then(setUser)
      .catch(() => {
        setToken(null);
        setUser(null);
      })
      .finally(() => setLoading(false));
  }, []);

  const login = useCallback(async (credentials) => {
    const data = await loginApi(credentials);
    setToken(data.token);
    setUser(data);
    return data;
  }, []);

  const register = useCallback(async (payload) => {
    const data = await registerApi(payload);
    setToken(data.token);
    setUser(data);
    return data;
  }, []);

  const logout = useCallback(() => {
    setToken(null);
    setUser(null);
  }, []);

  return { user, loading, login, register, logout };
}
